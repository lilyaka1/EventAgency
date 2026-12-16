package ru.eventagency.android.net;
import com.google.gson.JsonObject;
import java.util.List;
import java.util.Map;
import okhttp3.MultipartBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Part;
import retrofit2.http.Path;
import retrofit2.http.Query;
public interface Api {
    @POST("auth/login") Call<JsonObject> login(@Body Map<String, Object> body);
    @POST("auth/refresh") Call<JsonObject> refresh(@Body Map<String, String> body);
    @POST("auth/logout") Call<Void> logout(@Body Map<String, String> body);
    @GET("auth/me") Call<JsonObject> me();
    @POST("auth/password") Call<Void> password(@Body Map<String, String> body);
    @GET("items") Call<JsonObject> items( @Query("q") String query, @Query("page") int page,
        @Query("size") int size, @Query("archived") Boolean archived, @Query("status") String status,
            @Query("paid") Boolean paid);
    @GET("items/{id}") Call<JsonObject> item(@Path("id") String id);
    @POST("items") Call<JsonObject> createItem(@Body JsonObject item);
    @PUT("items/{id}") Call<JsonObject> updateItem(@Path("id") String id, @Body JsonObject item);
    @DELETE("items/{id}") Call<JsonObject> archive(@Path("id") String id);
    @POST("items/{id}/restore") Call<JsonObject> restore(@Path("id") String id);
    @DELETE("items/{id}/permanent") Call<Void> delete(@Path("id") String id);
    @GET("items/{id}/notes") Call<List<JsonObject>> notes(@Path("id") String id);
    @POST("items/{id}/notes") Call<JsonObject> addNote(@Path("id") String id, @Body Map<String, Object> note);
    @PUT("items/{id}/notes/{noteId}") Call<JsonObject> updateNote( @Path("id") String id,
        @Path("noteId") String noteId, @Body Map<String, Object> note);
    @DELETE("items/{id}/notes/{noteId}") Call<Void> deleteNote(@Path("id") String id, @Path("noteId") String noteId);
    @POST("items/bulk") Call<JsonObject> bulk(@Body Map<String, Object> body);
    @Multipart @POST("items/import/preview") Call<JsonObject> preview(@Part MultipartBody
        .Part file, @Query("mode") String mode);
    @Multipart @POST("items/import/apply") Call<JsonObject> applyImport(@Part MultipartBody
        .Part file, @Query("mode") String mode);
    @GET("items/export") Call<ResponseBody> export( @Query("q") String query, @Query("archived") Boolean archived,
        @Query("status") String status, @Query("paid") Boolean paid);
    @GET("references") Call<List<JsonObject>> references();
    @GET("references/statuses") Call<List<JsonObject>> statuses();
    @GET("clients") Call<List<JsonObject>> clients();
    @POST("references") Call<JsonObject> createReference(@Body Map<String, Object> reference);
    @PUT("references/{id}") Call<JsonObject> updateReference( @Path("id") String id,
        @Body Map<String, Object> reference);
    @GET("analytics/summary") Call<JsonObject> analytics();
    @GET("admin/users") Call<JsonObject> users(@Query("page") int page, @Query("size") int size);
    @GET("admin/audit") Call<JsonObject> audit(@Query("q") String query, @Query("page") int page);
    @POST("admin/users") Call<JsonObject> createUser(@Body Map<String, Object> body);
    @PUT("admin/users/{id}") Call<JsonObject> updateUser(@Path("id") String id, @Body Map<String, Object> body);
    @POST("admin/users/{id}/reset-password") Call<JsonObject> resetPassword(@Path("id") String id);
}
