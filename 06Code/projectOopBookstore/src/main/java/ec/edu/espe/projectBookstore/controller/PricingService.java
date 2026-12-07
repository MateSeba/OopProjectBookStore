package ec.edu.espe.projectBookstore.controller;

import ec.edu.espe.projectBookstore.model.Order;
import ec.edu.espe.projectBookstore.model.OrderDetail;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
/**
 *
 * @author Mateo Dominguez, Brain Training, @ESPE
 */
public class PricingService {
    public record PriceBreakdown(int units, BigDecimal subtotal, BigDecimal discountRate,
                                 BigDecimal discount, BigDecimal taxableBase, BigDecimal iva,
                                 BigDecimal shipping, BigDecimal total) { }

    public static final BigDecimal DEFAULT_IVA_RATE = new BigDecimal("0.15");
    private static final int UNITS_FOR_5_PERCENT = 5;
    private static final int UNITS_FOR_10_PERCENT = 10;
    private static final BigDecimal DISCOUNT_5 = new BigDecimal("0.05");
    private static final BigDecimal DISCOUNT_10 = new BigDecimal("0.10");
    private static final BigDecimal SHIPPING_COST = new BigDecimal("3.00");
    private static final BigDecimal FREE_SHIPPING_FROM = new BigDecimal("50.00");

    private final BigDecimal ivaRate;

    public PricingService() {
        this(DEFAULT_IVA_RATE);
    }

    public PricingService(BigDecimal ivaRate) {
        if (ivaRate == null || ivaRate.signum() < 0 || ivaRate.compareTo(BigDecimal.ONE) > 0) {
            throw new IllegalArgumentException("La tasa de IVA debe estar entre 0 y 1.");
        }
        this.ivaRate = ivaRate;
    }

    public PriceBreakdown calculate(List<OrderDetail> details) {
        BigDecimal subtotal = BigDecimal.ZERO;
        int units = 0;
        for (OrderDetail d : details) {
            subtotal = subtotal.add(money(d.getUnitPrice()).multiply(BigDecimal.valueOf(d.getQuantity())));
            units += d.getQuantity();
        }
        subtotal = round(subtotal);

        if (units == 0) {
            BigDecimal zero = round(BigDecimal.ZERO);
            return new PriceBreakdown(0, zero, BigDecimal.ZERO, zero, zero, zero, zero, zero);
        }

        BigDecimal rate = discountRate(units);
        BigDecimal discount = round(subtotal.multiply(rate));
        BigDecimal base = subtotal.subtract(discount);
        BigDecimal iva = round(base.multiply(ivaRate));
        BigDecimal shipping = shipping(base);
        BigDecimal total = base.add(iva).add(shipping);
        return new PriceBreakdown(units, subtotal, rate, discount, base, iva, shipping, total);
    }

    public PriceBreakdown calculate(Order order) {
        PriceBreakdown breakdown = calculate(order.getDetails());
        order.setTotal(breakdown.total().floatValue());
        return breakdown;
    }

    public BigDecimal discountRate(int units) {
        if (units >= UNITS_FOR_10_PERCENT) {
            return DISCOUNT_10;
        }
        return units >= UNITS_FOR_5_PERCENT ? DISCOUNT_5 : BigDecimal.ZERO;
    }

    public BigDecimal shipping(BigDecimal baseAfterDiscount) {
        return baseAfterDiscount.compareTo(FREE_SHIPPING_FROM) >= 0 ? round(BigDecimal.ZERO) : SHIPPING_COST;
    }

    public BigDecimal change(BigDecimal total, BigDecimal paid) {
        if (paid.compareTo(total) < 0) {
            throw new IllegalArgumentException("El monto recibido es menor al total.");
        }
        return round(paid.subtract(total));
    }

    private BigDecimal money(float value) {
        return new BigDecimal(Float.toString(value));
    }

    private BigDecimal round(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }
}