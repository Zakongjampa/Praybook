package com.prayer.demo.tsok;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.prayer.demo.books.Book;
import com.prayer.demo.books.BookMapper;
import com.prayer.demo.books.BookPublicationStatus;
import com.prayer.demo.books.BookRepo;
import com.prayer.demo.prayers.Prayer;
import com.prayer.demo.prayers.PrayerDTO;
import com.prayer.demo.prayers.PrayerMapper;
import com.prayer.demo.prayers.PrayerRepo;
import com.prayer.demo.user.User;
import com.prayer.demo.user.UserRepo;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import jakarta.persistence.EntityManager;

@Service
public class TsokService {
    private static final int MAX_TSOKS_PER_USER = 3;

    private final TsokRepo tsokRepo;
    private final TsokParticipantRepo participantRepo;
    private final TsokLikeRepo likeRepo;
    private final PrayerRepo prayerRepo;
    private final BookRepo bookRepo;
    private final TsokTokenService tokenService;
    private final EntityManager entityManager;
    private final UserRepo userRepo;

    public TsokService(
            TsokRepo tsokRepo,
            TsokParticipantRepo participantRepo,
            TsokLikeRepo likeRepo,
            PrayerRepo prayerRepo,
            BookRepo bookRepo,
            TsokTokenService tokenService,
            EntityManager entityManager,
            UserRepo userRepo) {
        this.tsokRepo = tsokRepo;
        this.participantRepo = participantRepo;
        this.likeRepo = likeRepo;
        this.prayerRepo = prayerRepo;
        this.bookRepo = bookRepo;
        this.tokenService = tokenService;
        this.entityManager = entityManager;
        this.userRepo = userRepo;
    }

    @Transactional
    public TsokCreatedResponse create(TsokRequest request, String baseUrl, String username) {
        User owner = userRepo.findByUsernameIgnoreCaseForUpdate(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
        if (tsokRepo.countByOwnerId(owner.getId()) >= MAX_TSOKS_PER_USER) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "An account can have at most " + MAX_TSOKS_PER_USER + " Tsoks");
        }

        TsokType type = request.type() == null ? TsokType.PRAYER : request.type();
        List<TsokEntry> entries = createEntries(request, type);
        String shareToken = tokenService.createToken();
        String manageToken = tokenService.createToken();

        Tsok tsok = new Tsok();
        tsok.setName(request.name().trim());
        tsok.setType(type);
        tsok.setShareTokenHash(tokenService.hash(shareToken));
        tsok.setOwnerShareToken(shareToken);
        tsok.setManageTokenHash(tokenService.hash(manageToken));
        tsok.setOwner(owner);
        tsok.replaceEntries(entries);
        Tsok saved = tsokRepo.save(tsok);

        return new TsokCreatedResponse(saved.getName(), shareUrl(baseUrl, shareToken),
                manageToken, saved.getType(), prayerEntryResponses(saved), bookEntryResponses(saved));
    }

    @Transactional
    public List<TsokSummaryResponse> listMine(String username) {
        User owner = userRepo.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
        return tsokRepo.findByOwnerIdOrderByIdDesc(owner.getId()).stream()
                .map(tsok -> {
                    String token = tsok.getOwnerShareToken();
                    if (token == null) {
                        token = tokenService.createToken();
                        tsok.setOwnerShareToken(token);
                    }
                    return new TsokSummaryResponse(tsok.getId(), tsok.getName(), tsok.getType(),
                            token, tsok.getEntries().size());
                })
                .toList();
    }

    @Transactional
    public void deleteMine(Long id, String username) {
        User owner = userRepo.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
        Tsok tsok = tsokRepo.findById(id)
                .filter(item -> item.getOwner() != null
                        && owner.getId().equals(item.getOwner().getId()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tsok not found"));
        tsokRepo.delete(tsok);
    }

    @Transactional(readOnly = true)
    public TsokResponse getShared(String shareToken, String baseUrl) {
        Tsok tsok = findByShareToken(shareToken);
        return toResponse(tsok, baseUrl, shareToken);
    }

    @Transactional
    public TsokResponse update(String shareToken, String manageToken, TsokRequest request, String baseUrl) {
        Tsok tsok = findByShareToken(shareToken);
        verifyManageToken(tsok, manageToken);
        TsokType type = request.type() == null ? TsokType.PRAYER : request.type();
        List<TsokEntry> entries = createEntries(request, type);
        tsok.setName(request.name().trim());
        tsok.replaceEntries(List.of());
        entityManager.flush();
        tsok.setType(type);
        tsok.replaceEntries(entries);
        return toResponse(tsok, baseUrl, shareToken);
    }

    @Transactional
    public void delete(String shareToken, String manageToken) {
        Tsok tsok = findByShareToken(shareToken);
        verifyManageToken(tsok, manageToken);
        tsokRepo.delete(tsok);
    }

    @Transactional
    public TsokParticipantResponse createParticipant(String shareToken) {
        Tsok tsok = findByShareToken(shareToken);
        String participantToken = tokenService.createToken();
        TsokParticipant participant = new TsokParticipant();
        participant.setTsok(tsok);
        participant.setTokenHash(tokenService.hash(participantToken));
        participant.setPosition(0);
        participantRepo.save(participant);
        return new TsokParticipantResponse(participantToken, participant.getPosition());
    }

    @Transactional(readOnly = true)
    public TsokProgressResponse getProgress(String shareToken, String participantToken) {
        return new TsokProgressResponse(findParticipant(shareToken, participantToken).getPosition());
    }

    @Transactional
    public TsokProgressResponse updateProgress(
            String shareToken,
            String participantToken,
            TsokProgressRequest request) {
        TsokParticipant participant = findParticipant(shareToken, participantToken);
        if (request.position() > participant.getTsok().getEntries().size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Position must refer to a prayer in the sequence or its completed position");
        }
        participant.setPosition(request.position());
        return new TsokProgressResponse(participant.getPosition());
    }

    @Transactional
    public boolean likePrayer(String shareToken, String participantToken, Long prayerId) {
        TsokParticipant participant = findParticipant(shareToken, participantToken);
        if (participant.getTsok().getType() != TsokType.PRAYER) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Prayer is not in this Tsok");
        }
        Prayer prayer = prayerRepo.findById(prayerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Prayer not found"));
        boolean included = participant.getTsok().getEntries().stream()
                .anyMatch(entry -> entry.getPrayer().getNumber() == prayerId);
        if (!included) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Prayer is not in this Tsok");
        }
        if (likeRepo.existsByParticipantAndPrayer(participant, prayer)) {
            return false;
        }
        likeRepo.save(new TsokLike(participant, prayer));
        return true;
    }

    private List<TsokEntry> createEntries(TsokRequest request, TsokType type) {
        List<Long> ids = type == TsokType.PRAYER ? request.prayerIds() : request.bookIds();
        List<Long> otherIds = type == TsokType.PRAYER ? request.bookIds() : request.prayerIds();
        if (ids == null || ids.isEmpty() || ids.size() > 100
                || (otherIds != null && !otherIds.isEmpty())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "A Tsok must contain 1 to 100 entries of only its selected type");
        }

        if (type == TsokType.PRAYER) {
            return createPrayerEntries(getPrayersInOrder(ids));
        }
        return createBookEntries(getBooksInOrder(ids));
    }

    private List<Prayer> getPrayersInOrder(List<Long> prayerIds) {
        if (new HashSet<>(prayerIds).size() != prayerIds.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Prayer IDs must not be repeated");
        }
        Map<Long, Prayer> prayersById = prayerRepo.findAllById(prayerIds).stream()
                .collect(Collectors.toMap(Prayer::getNumber, Function.identity()));
        if (prayersById.size() != prayerIds.size()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "One or more prayers were not found");
        }
        return prayerIds.stream().map(prayersById::get).toList();
    }

    private List<Book> getBooksInOrder(List<Long> bookIds) {
        if (new HashSet<>(bookIds).size() != bookIds.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Book IDs must not be repeated");
        }
        Map<Long, Book> booksById = bookRepo.findAllById(bookIds).stream()
                .collect(Collectors.toMap(Book::getId, Function.identity()));
        if (booksById.size() != bookIds.size()
                || booksById.values().stream().anyMatch(
                        book -> book.getPublicationStatus() != BookPublicationStatus.PUBLISHED)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "One or more published books were not found");
        }
        return bookIds.stream().map(booksById::get).toList();
    }

    private List<TsokEntry> createPrayerEntries(List<Prayer> prayers) {
        List<TsokEntry> entries = new ArrayList<>(prayers.size());
        for (int position = 0; position < prayers.size(); position++) {
            entries.add(new TsokEntry(prayers.get(position), position));
        }
        return entries;
    }

    private List<TsokEntry> createBookEntries(List<Book> books) {
        List<TsokEntry> entries = new ArrayList<>(books.size());
        for (int position = 0; position < books.size(); position++) {
            entries.add(new TsokEntry(books.get(position), position));
        }
        return entries;
    }

    private TsokResponse toResponse(Tsok tsok, String baseUrl, String shareToken) {
        return new TsokResponse(tsok.getName(), shareUrl(baseUrl, shareToken),
                tsok.getType(), prayerEntryResponses(tsok), bookEntryResponses(tsok));
    }

    private List<TsokEntryResponse> prayerEntryResponses(Tsok tsok) {
        if (tsok.getType() != TsokType.PRAYER) {
            return List.of();
        }
        return tsok.getEntries().stream()
                .map(entry -> new TsokEntryResponse(entry.getPosition(), toDto(entry.getPrayer())))
                .toList();
    }

    private List<TsokBookEntryResponse> bookEntryResponses(Tsok tsok) {
        if (tsok.getType() != TsokType.BOOK) {
            return List.of();
        }
        return tsok.getEntries().stream()
                .map(entry -> {
                    Book book = entry.getBook();
                    if (book.getPublicationStatus() != BookPublicationStatus.PUBLISHED) {
                        throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Book not found");
                    }
                    return new TsokBookEntryResponse(entry.getPosition(), BookMapper.toDTO(book));
                })
                .toList();
    }

    private PrayerDTO toDto(Prayer prayer) {
        return PrayerMapper.toDTO(prayer);
    }

    private Tsok findByShareToken(String shareToken) {
        if (shareToken == null || shareToken.isBlank()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Tsok not found");
        }
        return tsokRepo.findByShareTokenHash(tokenService.hash(shareToken))
                .or(() -> tsokRepo.findByOwnerShareToken(shareToken))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tsok not found"));
    }

    private TsokParticipant findParticipant(String shareToken, String participantToken) {
        if (participantToken == null || participantToken.isBlank()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Participant not found");
        }
        Tsok tsok = findByShareToken(shareToken);
        return participantRepo.findByTokenHashAndTsokId(
                        tokenService.hash(participantToken), tsok.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Participant not found"));
    }

    private void verifyManageToken(Tsok tsok, String manageToken) {
        if (manageToken == null || manageToken.isBlank()
                || !tsok.getManageTokenHash().equals(tokenService.hash(manageToken))) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Tsok not found");
        }
    }

    private String shareUrl(String baseUrl, String shareToken) {
        return baseUrl + "/api/v1/tsoks/" + shareToken;
    }
}
