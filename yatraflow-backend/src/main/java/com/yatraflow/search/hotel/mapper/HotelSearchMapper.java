
package com.yatraflow.search.hotel.mapper;

import com.yatraflow.admin.hotel.entity.Hotel;
import com.yatraflow.admin.hotel.entity.HotelImage;
import com.yatraflow.search.hotel.document.HotelSearchDocument;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.ReportingPolicy;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

@Mapper(
        componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.IGNORE
)
public interface HotelSearchMapper {

    @Mapping(
            target = "id",
            expression = "java(hotel.getId() != null ? hotel.getId().toString() : null)"
    )
    @Mapping(target = "locationId", source = "location.id")
    @Mapping(target = "locationName", source = "location.name")
    @Mapping(target = "locationDisplayName", source = "location.displayName")
    @Mapping(target = "locationActive", source = "location.active")
    @Mapping(target = "state", source = "location.state")
    @Mapping(target = "country", source = "location.country")
    @Mapping(target = "countryCode", source = "location.countryCode")
    @Mapping(target = "amenities", ignore = true)
    @Mapping(target = "featuredImageUrl", source = "images", qualifiedByName = "featuredImageUrl")
    HotelSearchDocument toSearchDocument(Hotel hotel);

    @Named("featuredImageUrl")
    default String featuredImageUrl(List<HotelImage> images) {
        if (images == null || images.isEmpty()) {
            return null;
        }

        return images.stream()
                .filter(Objects::nonNull)
                .filter(img -> Boolean.TRUE.equals(img.getFeatured()))
                .findFirst()
                .or(() -> images.stream()
                        .filter(Objects::nonNull)
                        .min(Comparator.comparing(
                                HotelImage::getDisplayOrder,
                                Comparator.nullsLast(Comparator.naturalOrder())
                        )))
                .map(HotelImage::getImageUrl)
                .orElse(null); // ✅ 100% NPE Safe!
    }

}
