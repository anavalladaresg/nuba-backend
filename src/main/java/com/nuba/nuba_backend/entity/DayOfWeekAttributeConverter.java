package com.nuba.nuba_backend.entity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.time.DayOfWeek;

/**
 * Stores {@link DayOfWeek} values as ISO-8601 integers (Monday=1 ... Sunday=7).
 */
@Converter(autoApply = false)
public class DayOfWeekAttributeConverter implements AttributeConverter<DayOfWeek, Short> {

    @Override
    public Short convertToDatabaseColumn(DayOfWeek attribute) {
        return attribute == null ? null : (short) attribute.getValue();
    }

    @Override
    public DayOfWeek convertToEntityAttribute(Short dbData) {
        return dbData == null ? null : DayOfWeek.of(dbData);
    }
}
