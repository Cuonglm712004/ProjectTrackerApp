package com.example.projecttrackerappforadmin.repository;

import androidx.room.TypeConverter; // Room annotation for type mapping
import com.google.gson.Gson; // Library for JSON conversion
import com.google.gson.reflect.TypeToken; // Handles generic type tokens
import java.lang.reflect.Type; // For reflection
import java.util.List; // List interface

/**
 * Converter utility to help Room store complex types like Lists.
 * SQL databases cannot natively store List<String>, so we convert them to JSON strings.
 */
public class Converters {

    /**
     * Converts a JSON String back into a List of Strings.
     */
    @TypeConverter
    public static List<String> fromString(String value) {
        Type listType = new TypeToken<List<String>>() {}.getType(); // Define target type
        return new Gson().fromJson(value, listType); // Deserialize JSON to List
    }

    /**
     * Converts a List of Strings into a single JSON String for DB storage.
     */
    @TypeConverter
    public static String fromList(List<String> list) {
        Gson gson = new Gson(); // Initialize engine
        return gson.toJson(list); // Serialize List to JSON String
    }
}
