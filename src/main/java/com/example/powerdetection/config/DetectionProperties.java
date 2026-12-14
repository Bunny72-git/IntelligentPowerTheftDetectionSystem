package com.example.powerdetection.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;

import java.math.BigDecimal;

@ConfigurationProperties(prefix = "app.detection")
@Validated
public class DetectionProperties {
    @DecimalMin("0.1")
    @DecimalMax("1000")
    private BigDecimal variationPercent = new BigDecimal("80");

    @DecimalMin("0.1")
    private BigDecimal minimumBaselineKwh = BigDecimal.ONE;

    public BigDecimal getVariationPercent() { return variationPercent; }
    public void setVariationPercent(BigDecimal variationPercent) { this.variationPercent = variationPercent; }
    public BigDecimal getMinimumBaselineKwh() { return minimumBaselineKwh; }
    public void setMinimumBaselineKwh(BigDecimal minimumBaselineKwh) { this.minimumBaselineKwh = minimumBaselineKwh; }
}
