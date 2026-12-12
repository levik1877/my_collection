package ru.MyCollection.App.dto;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import java.util.Map;

public class AdminRowDto {
    private final Map<String, Object> values;
    public AdminRowDto(Map<String, Object> values) { this.values = values; }
    @JsonAnyGetter
    public Map<String, Object> values() { return values; }
}
