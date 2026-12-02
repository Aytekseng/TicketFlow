package com.aytekaksu.ticketflow.exception;

import lombok.Getter;

@Getter
public enum ErrorCode {
    DATA_INTEGRITY_VIOLATION("ITSM_DB_1001", "Veri bütünlüğü ihlali: Zorunlu bir alan eksik veya kayıt başka bir kayıtla çakışıyor."),
    VALIDATION_ERROR("ITSM_VAL_1002", "Geçersiz veri formatı algılandı."),
    RESOURCE_ALREADY_EXISTS("ITSM_DB_1003", "Gönderilen kaynak zaten mevcut."),
    RESOURCE_NOT_FOUND("ITSM_DB_1004", "İstenen kaynak bulunamadı."),
    BUSINESS_RULE_VIOLATION("ITSM_BIZ_2001", "İş kuralı ihlali: Bu işlem mevcut durumda gerçekleştirilemez."),
    FORBIDDEN("ITSM_SEC_4003", "Güvenlik ihlali: Bu işlem için yeterli rol veya sahiplik yetkisine sahip değilsiniz."),
    INTERNAL_ERROR("ITSM_SYS_5000", "Beklenmeyen bir sistem hatası oluştu. Lütfen daha sonra tekrar deneyin.");

    private final String code;
    private final String defaultMessage;

    ErrorCode(String code, String defaultMessage) {
        this.code = code;
        this.defaultMessage = defaultMessage;
    }
}
