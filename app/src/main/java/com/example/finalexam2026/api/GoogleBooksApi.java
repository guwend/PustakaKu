package com.example.finalexam2026.api;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

/**
 * Retrofit description of the Google Books API.
 * An API key is required in practice: keyless requests share a global quota that is usually exhausted.
 * The key comes from local.properties (GOOGLE_BOOKS_API_KEY) via BuildConfig.
 */
public interface GoogleBooksApi {

    /**
     * e.g. GET https://www.googleapis.com/books/v1/volumes?q=isbn:9780132350884&maxResults=10&key=...
     * Passing null as apiKey leaves the "key" parameter out.
     */
    @GET("books/v1/volumes")
    Call<GoogleBooksResponse> searchVolumes(@Query("q") String query,
                                            @Query("maxResults") int maxResults,
                                            @Query("key") String apiKey);
}
