package dev.thezexquex.yasmpp.gamesettings;

import java.util.function.Consumer;
import java.util.function.Supplier;

public abstract class GameSetting<T> {
    private final String id;
    private final String description;
    private final Supplier<T> getter;
    private final Consumer<T> setter;
    private final Supplier<T> defaultValue;

    /**
     * @param defaultValue the value of a freshly created configuration, restored by {@code /game reset}
     */
    public GameSetting(String id, String description, Supplier<T> getter, Consumer<T> setter, Supplier<T> defaultValue) {
        this.id = id;
        this.description = description;
        this.getter = getter;
        this.setter = setter;
        this.defaultValue = defaultValue;
    }

    public String id() {
        return id;
    }

    public String description() {
        return description;
    }

    public T getValue() {
        return getter.get();
    }

    public void setValue(T value) {
        setter.accept(value);
    }

    public void resetToDefault() {
        setValue(defaultValue.get());
    }

    /**
     * @throws IllegalArgumentException if the value can not be parsed
     */
    public abstract void setValueFromString(String value);

    public abstract String getValueAsString();
}
