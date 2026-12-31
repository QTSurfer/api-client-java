package com.qtsurfer.api.client.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import com.fasterxml.jackson.databind.JsonNode;
import com.qtsurfer.api.client.invoker.ApiClient;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.StringJoiner;

/**
 * Starting funds expressed as one amount or an amount per quote currency.
 * The wire representation is a JSON number or object.
 */
public final class InitialFunding {
    private final BigDecimal amount;
    private final Map<String, BigDecimal> amountsByCurrency;

    private InitialFunding(BigDecimal amount, Map<String, BigDecimal> amountsByCurrency) {
        this.amount = amount;
        this.amountsByCurrency = amountsByCurrency;
    }

    /**
     * Fund each account with the same amount in its own quote currency.
     *
     * @param amount the amount in the account's currency
     * @return the scalar funding configuration
     */
    public static InitialFunding of(Number amount) {
        return new InitialFunding(decimal(amount), null);
    }

    /**
     * Fund accounts by their quote currency.
     *
     * @param amountsByCurrency amount for each quote currency
     * @return the currency-specific funding configuration
     */
    public static InitialFunding byCurrency(Map<String, ? extends Number> amountsByCurrency) {
        Map<String, BigDecimal> amounts = new LinkedHashMap<>();
        amountsByCurrency.forEach((currency, amount) -> amounts.put(currency, decimal(amount)));
        return new InitialFunding(null, Map.copyOf(amounts));
    }

    /**
     * Read the scalar amount when the configuration uses one amount.
     *
     * @return the scalar amount or {@code null} for currency-specific funds
     */
    public BigDecimal getAmount() {
        return amount;
    }

    /**
     * Read the amounts when the configuration is currency-specific.
     *
     * @return the immutable currency map or {@code null} for scalar funds
     */
    public Map<String, BigDecimal> getAmountsByCurrency() {
        return amountsByCurrency;
    }

    /**
     * Read an amount or a map of numeric amounts from JSON.
     *
     * @param value the wire value
     * @return the corresponding funding configuration
     */
    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static InitialFunding fromJson(JsonNode value) {
        if (value.isNumber()) {
            return of(value.decimalValue());
        }
        if (!value.isObject()) {
            throw new IllegalArgumentException("Expected a numeric amount or amounts by currency");
        }
        Map<String, BigDecimal> amounts = new LinkedHashMap<>();
        value.fields().forEachRemaining(field -> {
            if (!field.getValue().isNumber()) {
                throw new IllegalArgumentException("Expected a numeric amount for " + field.getKey());
            }
            amounts.put(field.getKey(), field.getValue().decimalValue());
        });
        return byCurrency(amounts);
    }

    /**
     * Return the unwrapped amount or currency map for JSON serialization.
     *
     * @return the wire amount or currency map
     */
    @JsonValue
    public Object toJson() {
        return amount != null ? amount : amountsByCurrency;
    }

    /**
     * Encode the funding value for generated model query-string helpers.
     *
     * @param prefix the generated query parameter name
     * @return the encoded query fields
     */
    public String toUrlQueryString(String prefix) {
        if (amount != null) {
            return prefix + "=" + ApiClient.urlEncode(amount.toPlainString());
        }
        StringJoiner fields = new StringJoiner("&");
        amountsByCurrency.forEach((currency, value) ->
                fields.add(prefix + "[" + ApiClient.urlEncode(currency) + "]=" + ApiClient.urlEncode(value.toPlainString())));
        return fields.toString();
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof InitialFunding funding
                && Objects.equals(amount, funding.amount)
                && Objects.equals(amountsByCurrency, funding.amountsByCurrency);
    }

    @Override
    public int hashCode() {
        return Objects.hash(amount, amountsByCurrency);
    }

    @Override
    public String toString() {
        return toJson().toString();
    }

    private static BigDecimal decimal(Number amount) {
        return new BigDecimal(Objects.requireNonNull(amount, "amount").toString()).stripTrailingZeros();
    }
}
