package ro.universitate.erasmus.entity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * JPA converter persisting {@link AcademicYear} value objects as {@code VARCHAR}.
 */
@Converter
public class AcademicYearConverter implements AttributeConverter<AcademicYear, String> {
    @Override
    public String convertToDatabaseColumn(AcademicYear attribute) {
        return attribute == null ? null : attribute.value();
    }

    @Override
    public AcademicYear convertToEntityAttribute(String dbData) {
        return AcademicYear.raw(dbData);
    }
}
