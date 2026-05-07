package com.heima.stroke.handler.valuation;

public class BasicValuation implements Valuation {

    private final Valuation valuation;

    public BasicValuation(Valuation valuation) {
        this.valuation = valuation;
    }

    @Override
    public float calculation(float km) {
        // 基础装饰层：本身不加价，只透传链路
        return valuation == null ? 0F : valuation.calculation(km);
    }
}