package com.example.finalexam2026.api;

import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/** Builds shared Retrofit instances for the Google Books and Open Library APIs. */
public final class ApiClient {
    private static final String GOOGLE_BASE_URL = "https://www.googleapis.com/";
    private static final String OPEN_LIBRARY_BASE_URL = "https://openlibrary.org/";

    private static GoogleBooksApi googleBooksApi;
    private static OpenLibraryApi openLibraryApi;

    private ApiClient() {
    }

    public static synchronized GoogleBooksApi getGoogleBooksApi() {
        if (googleBooksApi == null) {
            googleBooksApi = build(GOOGLE_BASE_URL).create(GoogleBooksApi.class);
        }
        return googleBooksApi;
    }

    public static synchronized OpenLibraryApi getOpenLibraryApi() {
        if (openLibraryApi == null) {
            openLibraryApi = build(OPEN_LIBRARY_BASE_URL).create(OpenLibraryApi.class);
        }
        return openLibraryApi;
    }

    private static Retrofit build(String baseUrl) {
        return new Retrofit.Builder()
                .baseUrl(baseUrl)
                .addConverterFactory(GsonConverterFactory.create())
                .build();
    }
}
