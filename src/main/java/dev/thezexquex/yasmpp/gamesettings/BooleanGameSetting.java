package dev.thezexquex.yasmpp.gamesettings;

import java.util.function.Consumer;
import java.util.function.Supplier;

public class BooleanGameSetting extends GameSetting<Boolean> {
    public BooleanGameSetting(String id, String description, Supplier<Boolean> getter, Consumer<Boolean> setter, Supplier<Boolean> defaultValue) {
        super(id, description, getter, setter, defaultValue);
    }

    @Override
    public void setValueFromString(String value) {
        if (!value.equalsIgnoreCase("true") && !value.equalsIgnoreCase("false")) {
            throw new IllegalArgumentException("Not a boolean: " + value);
        }
        setValue(Boolean.parseBoolean(value));
    }

    @Override
    public String getValueAsString() {
        return String.valueOf(getValue());
    }
}
