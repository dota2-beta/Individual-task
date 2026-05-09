package com.abs.model;

import java.util.HashMap;
import java.util.Map;

public record Participant(String lastName, String firstName, String middleName,
                          String university, String city, String faculty) {
    public String get(String key) {
        return switch (key.toLowerCase()) {
            case "lastname" -> lastName;
            case "firstname" -> firstName;
            case "middlename" -> middleName;
            case "university" -> university;
            case "city" -> city;
            case "faculty" -> faculty;
            default -> "";
        };
    }

    public Map<String, String> toMap() {
        Map<String, String> map = new HashMap<>();
        map.put("lastname", lastName);
        map.put("firstname", firstName);
        map.put("middlename", middleName);
        map.put("university", university);
        map.put("city", city);
        map.put("faculty", faculty);
        return map;
    }
}
