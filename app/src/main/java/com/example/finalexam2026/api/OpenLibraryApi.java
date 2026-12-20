package com.example.finalexam2026.api;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Headers;
import retrofit2.http.Path;
import retrofit2.http.Query;

/**
 * Retrofit description of the Open Library API (https://openlibrary.org/developers/api).
 * Free, no API key and no daily quota, so PustakaKu uses it when Google Books is unavailable.
 */
public interface OpenLibraryApi {

    String FIELDS = "key,title,subtitle,author_name,publisher,first_publish_year,isbn,cover_i,subject";
    String USER_AGENT = "User-Agent: PustakaKu/1.0 (Android library app)";

    /**
     * e.g. GET https://openlibrary.org/search.json?isbn=9780132350884&limit=10
     * or   GET https://openlibrary.org/search.json?q=atomic+habits&limit=10
     * Retrofit leaves out a query parameter whose value is null, so pass either q or isbn.
     */
    @Headers(USER_AGENT)
    @GET("search.json?fields=" + FIELDS)
    Call<OpenLibraryResponse> search(@Query("q") String query,
                                     @Query("isbn") String isbn,
                                     @Query("limit") int limit);

    /** e.g. GET https://openlibrary.org/isbn/9781612680194.json: the exact edition (publisher, date). */
    @Headers(USER_AGENT)
    @GET("isbn/{isbn}.json")
    Call<OpenLibraryResponse.Edition> getEdition(@Path("isbn") String isbn);

    /** e.g. GET https://openlibrary.org/works/OL17930368W.json (used for the synopsis). */
    @Headers(USER_AGENT)
    @GET("{workKey}.json")
    Call<OpenLibraryResponse.Work> getWork(@Path(value = "workKey", encoded = true) String workKey);
}
