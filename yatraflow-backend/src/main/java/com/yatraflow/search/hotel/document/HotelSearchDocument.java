
package com.yatraflow.search.hotel.document;

import com.yatraflow.admin.hotel.enums.HotelAmenity;
import com.yatraflow.admin.hotel.enums.HotelCategory;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

import java.time.Instant;
import java.util.Set;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(indexName = "hotels", createIndex = true)
public class HotelSearchDocument {

    @Id
    private String id;

    @Field(type = FieldType.Keyword)
    private String hotelCode;

    @Field(type = FieldType.Text)
    private String name;

    @Field(type = FieldType.Keyword)
    private String slug;

    @Field(type = FieldType.Text)
    private String description;

    @Field(type = FieldType.Keyword)
    private HotelCategory category;

    // Location information
    @Field(type = FieldType.Long)
    private Long locationId;

    @Field(type = FieldType.Search_As_You_Type)
    private String locationName;

    @Field(type = FieldType.Text)
    private String locationDisplayName;

    @Field(type = FieldType.Boolean)
    private Boolean locationActive;

    @Field(type = FieldType.Keyword)
    private String state;

    @Field(type = FieldType.Keyword)
    private String country;

    @Field(type = FieldType.Keyword)
    private String countryCode;

    // Hotel address
    @Field(type = FieldType.Text)
    private String address;

    @Field(type = FieldType.Keyword)
    private String postalCode;

    // Hotel classification
    @Field(type = FieldType.Integer)
    private Integer starRating;

    // Coordinates
    @Field(type = FieldType.Double)
    private Double latitude;

    @Field(type = FieldType.Double)
    private Double longitude;

    @Field(type = FieldType.Date)
    private Instant createdAt;

    // Hotel facilities
    @Field(type = FieldType.Keyword)
    private Set<HotelAmenity> amenities;

    @Field(type = FieldType.Boolean)
    private Boolean featured;

    @Field(type = FieldType.Boolean)
    private Boolean active;

    @Field(type = FieldType.Keyword)
    private String status;

    // Listing image
    @Field(type = FieldType.Keyword, index = false)
    private String featuredImageUrl;
}
