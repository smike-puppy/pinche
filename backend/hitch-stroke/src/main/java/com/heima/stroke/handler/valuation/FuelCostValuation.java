package com.heima.stroke.handler.valuation;

public class FuelCostValuation implements Valuation {

    private Valuation valuation;

    public FuelCostValuation(Valuation valuation) {
        this.valuation = valuation;
    }

    @Override
    public float calculation(float km) {
        float price = 0F;
        if (valuation != null) {
            price += valuation.calculation(km);
        }

        // 燃油附加费一次性收取
        price += 1F;
        return price;
    }
}