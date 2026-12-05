package ru.eventagency.android.net;

import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import okhttp3.*;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import ru.eventagency.android.BuildConfig;
import ru.eventagency.android.security.TokenStore;

public final class ApiClient {
 private static Api api;
 public static synchronized Api get(TokenStore tokens) {
  if(api!=null)return api;
  OkHttpClient client=new OkHttpClient.Builder().connectTimeout(15,TimeUnit.SECONDS).readTimeout(25,TimeUnit.SECONDS)
   .addInterceptor(chain->{Request original=chain.request(); Request.Builder b=original.newBuilder().header("X-Correlation-ID",UUID.randomUUID().toString()); String access=tokens.accessToken; if(access!=null)b.header("Authorization","Bearer "+access); return chain.proceed(b.build());})
   .authenticator((route,response)->{
    if(responseCount(response)>1)return null;
    synchronized(tokens){String refresh=tokens.refresh(); if(refresh==null)return null;
     Request req=new Request.Builder().url(BuildConfig.API_BASE_URL+"auth/refresh").post(RequestBody.create("{\"refreshToken\":\""+refresh.replace("\\","\\\\").replace("\"","\\\"")+"\"}",MediaType.parse("application/json"))).build();
     try(Response res=new OkHttpClient().newCall(req).execute()){if(!res.isSuccessful()||res.body()==null){tokens.clear();return null;} com.google.gson.JsonObject data=com.google.gson.JsonParser.parseString(res.body().string()).getAsJsonObject(); tokens.accessToken=data.get("accessToken").getAsString(); tokens.saveRefresh(data.get("refreshToken").getAsString()); return response.request().newBuilder().header("Authorization","Bearer "+tokens.accessToken).build();}
     catch(Exception e){tokens.clear();return null;}}
   }).build();
  api=new Retrofit.Builder().baseUrl(BuildConfig.API_BASE_URL).client(client).addConverterFactory(GsonConverterFactory.create()).build().create(Api.class);return api;
 }
 private static int responseCount(Response response){int n=1;while((response=response.priorResponse())!=null)n++;return n;}
 private ApiClient(){}
}
