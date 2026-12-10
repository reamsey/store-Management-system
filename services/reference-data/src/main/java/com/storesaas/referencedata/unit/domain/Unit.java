package com.storesaas.referencedata.unit.domain;

import com.storesaas.platform.database.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.math.BigDecimal;

/**
 * Global measurement unit with bilingual English/Khmer names and conversion factor to a base unit.
 */
@Entity
@Table(name = "units")
public class Unit extends BaseEntity {

    @Column(name = "code", nullable = false, length = 32, unique = true)
    private String code;

    @Column(name = "name_en", nullable = false, length = 120)
    private String nameEn;

    @Column(name = "name_km", nullable = false, length = 120)
    private String nameKm;

    @Column(name = "base_unit_code", length = 32)
    private String baseUnitCode;

    @Column(name = "conversion_to_base", nullable = false, precision = 19, scale = 6)
    private BigDecimal conversionToBase = BigDecimal.ONE;

    @Column(name = "active", nullable = false)
    private boolean active = true;

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getNameEn() {
        return nameEn;
    }

    public void setNameEn(String nameEn) {
        this.nameEn = nameEn;
    }

    public String getNameKm() {
        return nameKm;
    }

    public void setNameKm(String nameKm) {
        this.nameKm = nameKm;
    }

    public String getBaseUnitCode() {
        return baseUnitCode;
    }

    public void setBaseUnitCode(String baseUnitCode) {
        this.baseUnitCode = baseUnitCode;
    }

    public BigDecimal getConversionToBase() {
        return conversionToBase;
    }

    public void setConversionToBase(BigDecimal conversionToBase) {
        this.conversionToBase = conversionToBase;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
