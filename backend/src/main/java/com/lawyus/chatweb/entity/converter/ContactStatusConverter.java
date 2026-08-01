package com.lawyus.chatweb.entity.converter;

import com.lawyus.chatweb.entity.ContactStatus;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * ContactStatus 与数据库 code 值的转换器
 * <p>
 * 使用显式 code 映射替代 {@code @Enumerated(ORDINAL)}，
 * 避免枚举声明顺序调整导致的数据错乱。
 */
@Converter(autoApply = true)
public class ContactStatusConverter implements AttributeConverter<ContactStatus, Integer> {

    @Override
    public Integer convertToDatabaseColumn(ContactStatus status) {
        return status != null ? status.getCode() : null;
    }

    @Override
    public ContactStatus convertToEntityAttribute(Integer code) {
        return code != null ? ContactStatus.fromCode(code) : null;
    }
}
