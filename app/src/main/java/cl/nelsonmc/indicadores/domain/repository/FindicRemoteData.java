package cl.nelsonmc.indicadores.domain.repository;

import cl.nelsonmc.indicadores.domain.model.DataIndicador;
import io.reactivex.Observable;
import retrofit2.http.GET;
import retrofit2.http.Path;

public interface FindicRemoteData {
    @GET("api/dolar")
    Observable<DataIndicador> getDataDolar();

    @GET("api/euro")
    Observable<DataIndicador> getDataEuro();

    @GET("api/uf")
    Observable<DataIndicador> getDataUF();

    @GET("api/ivp")
    Observable<DataIndicador> getDataIVP();

    @GET("api/ipc")
    Observable<DataIndicador> getDataIPC();

    @GET("api/utm")
    Observable<DataIndicador> getDataUTM();

    @GET("api/imacec")
    Observable<DataIndicador> getDataIMACEC();

    @GET("api/libra_cobre")
    Observable<DataIndicador> getDataLibraCobre();

    @GET("api/tasa_desempleo")
    Observable<DataIndicador> getDataDesempleo();

    @GET("api/bitcoin")
    Observable<DataIndicador> getDataBitcoin();

    @GET("api/ipsa")
    Observable<DataIndicador> getDataIPSA();

    @GET("api/{indicator}/{year}")
    Observable<DataIndicador> getDataForYear(@Path("indicator") String indicator,
                                             @Path("year") String year);
}
