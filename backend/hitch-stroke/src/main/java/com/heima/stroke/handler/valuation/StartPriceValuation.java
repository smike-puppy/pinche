package com.heima.stroke.handler.valuation;

public class StartPriceValuation implements Valuation {

    private final Valuation valuation;

    public StartPriceValuation(Valuation valuation) {
        this.valuation = valuation;
    }

    @Override
    public float calculation(float km) {
        float price = valuation == null ? 0F : valuation.calculation(km);

        // 起步价 + 超公里计费
        if (km <= 3F) {
            price += 13F;
        } else {
            price += 13F + (km - 3F) * 2.3F;
        }
        return price;
    }
}