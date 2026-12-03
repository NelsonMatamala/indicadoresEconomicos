package cl.nelsonmc.indicadores.domain.repository.retrofitdi;

import java.util.concurrent.TimeUnit;

import javax.inject.Singleton;

import cl.nelsonmc.indicadores.domain.repository.FindicRemoteData;
import cl.nelsonmc.indicadores.domain.repository.IndicadoresClRemoteData;
import dagger.Module;
import dagger.Provides;
import okhttp3.OkHttpClient;
import retrofit2.Retrofit;
import retrofit2.adapter.rxjava2.RxJava2CallAdapterFactory;
import retrofit2.converter.gson.GsonConverterFactory;

@Module
public class RetrofitModule {
    private static final String FINDIC_BASE_URL = "https://findic.cl/";
    private static final String INDICADORES_CL_BASE_URL = "https://indicadores.cl/";

    @Singleton
    @Provides
    GsonConverterFactory provideGsonConverterFactory(){
        return GsonConverterFactory.create();
    }

    @Singleton
    @Provides
    OkHttpClient provideOkHttpClient(){
        return new OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .build();
    }

    @Singleton
    @Provides
    RxJava2CallAdapterFactory providesRxJava2CallAdapterFactory(){
        return RxJava2CallAdapterFactory.create();
    }

    @Singleton
    @Provides
    FindicRemoteData provideFindicRemoteData(OkHttpClient client, GsonConverterFactory gsonConverterFactory,
                                             RxJava2CallAdapterFactory rxJava2CallAdapterFactory) {
        return createRetrofit(FINDIC_BASE_URL, client, gsonConverterFactory, rxJava2CallAdapterFactory)
                .create(FindicRemoteData.class);
    }

    @Singleton
    @Provides
    IndicadoresClRemoteData provideIndicadoresClRemoteData(OkHttpClient client,
                                                            GsonConverterFactory gsonConverterFactory,
                                                            RxJava2CallAdapterFactory rxJava2CallAdapterFactory) {
        return createRetrofit(INDICADORES_CL_BASE_URL, client, gsonConverterFactory, rxJava2CallAdapterFactory)
                .create(IndicadoresClRemoteData.class);
    }

    private Retrofit createRetrofit(String baseUrl, OkHttpClient client,
                                    GsonConverterFactory gsonConverterFactory,
                                    RxJava2CallAdapterFactory rxJava2CallAdapterFactory) {
        return new Retrofit.Builder()
                .baseUrl(baseUrl)
                .addConverterFactory(gsonConverterFactory)
                .addCallAdapterFactory(rxJava2CallAdapterFactory)
                .client(client)
                .build();
    }
}
