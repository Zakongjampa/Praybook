package com.prayer.demo.prayers;


public class PrayerMapper {
    public static Prayer toEntity(PrayerDTO dto) {
        if (dto == null) {
            return null;
        }
        Prayer prayer = new Prayer();
        prayer.setName(dto.getName());
        prayer.setContent(dto.getContent());
        prayer.setSourceBook(dto.getSourceBook());
        return prayer;
    }

    public static PrayerDTO toDTO(Prayer prayer) {
        if (prayer == null) {
            return null;
        }
        return new PrayerDTO(
                prayer.getNumber(),
                prayer.getName(),
                prayer.getContent(),
                prayer.getSourceBook()
        );
    }
}
