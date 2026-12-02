package cl.nelsonmc.indicadores.domain.repository;

import cl.nelsonmc.indicadores.domain.model.IndicadoresClData;
import io.reactivex.Observable;
import retrofit2.http.GET;
import retrofit2.http.Path;

public interface IndicadoresClRemoteData {
    @GET("api/v1/dolar.json")
    Observable<IndicadoresClData> getDataDolar();

    @GET("api/v1/euro.json")
    Observable<IndicadoresClData> getDataEuro();

    @GET("api/v1/uf.json")
    Observable<IndicadoresClData> getDataUF();

    @GET("api/v1/ipc.json")
    Observable<IndicadoresClData> getDataIPC();

    @GET("api/v1/utm.json")
    Observable<IndicadoresClData> getDataUTM();

    @GET("api/v1/imacec.json")
    Observable<IndicadoresClData> getDataIMACEC();

    @GET("api/v1/cobre.json")
    Observable<IndicadoresClData> getDataCobre();

    @GET("api/v1/desempleo.json")
    Observable<IndicadoresClData> getDataDesempleo();

    @GET("api/v1/historico/dolar/{year}.json")
    Observable<IndicadoresClData> getDolarForYear(@Path("year") String year);

    @GET("api/v1/historico/uf/{year}.json")
    Observable<IndicadoresClData> getUfForYear(@Path("year") String year);

    @GET("api/v1/historico/utm/{year}.json")
    Observable<IndicadoresClData> getUtmForYear(@Path("year") String year);
}
