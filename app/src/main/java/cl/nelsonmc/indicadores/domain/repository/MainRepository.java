package cl.nelsonmc.indicadores.domain.repository;

import static cl.nelsonmc.indicadores.BaseApplication.sharedPreferences;
import static cl.nelsonmc.indicadores.common.Constants.BITCOIN;
import static cl.nelsonmc.indicadores.common.Constants.CACHE_SOURCE_FINDIC;
import static cl.nelsonmc.indicadores.common.Constants.CACHE_SOURCE_INDICADORES_CL;
import static cl.nelsonmc.indicadores.common.Constants.CACHE_SOURCE_LEGACY;
import static cl.nelsonmc.indicadores.common.Constants.CACHE_SOURCE_MERGED;
import static cl.nelsonmc.indicadores.common.Constants.COBRE;
import static cl.nelsonmc.indicadores.common.Constants.DESEMPLEO;
import static cl.nelsonmc.indicadores.common.Constants.DOLAR;
import static cl.nelsonmc.indicadores.common.Constants.EURO;
import static cl.nelsonmc.indicadores.common.Constants.IMACEC;
import static cl.nelsonmc.indicadores.common.Constants.IPC;
import static cl.nelsonmc.indicadores.common.Constants.IPSA;
import static cl.nelsonmc.indicadores.common.Constants.IVP;
import static cl.nelsonmc.indicadores.common.Constants.UF;
import static cl.nelsonmc.indicadores.common.Constants.UTM;

import android.util.Log;

import androidx.lifecycle.MutableLiveData;

import org.threeten.bp.Instant;
import org.threeten.bp.LocalDate;
import org.threeten.bp.ZoneId;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import cl.nelsonmc.indicadores.domain.model.DataIndicador;
import cl.nelsonmc.indicadores.domain.model.IndicadorList;
import cl.nelsonmc.indicadores.domain.model.IndicadoresClData;
import cl.nelsonmc.indicadores.domain.model.IndicadoresClSerieItem;
import io.reactivex.Observable;
import io.reactivex.disposables.CompositeDisposable;
import io.reactivex.disposables.Disposable;
import io.reactivex.schedulers.Schedulers;
import io.reactivex.android.schedulers.AndroidSchedulers;

public class MainRepository {
    private static final String TAG = "MainRepository";
    private static final ZoneId CHILE_ZONE = ZoneId.of("America/Santiago");

    private final IndicadoresClRemoteData indicadoresCl;
    private final FindicRemoteData findic;
    private final CompositeDisposable disposables = new CompositeDisposable();

    public final MutableLiveData<List<IndicadorList>> dolar = new MutableLiveData<>();
    public final MutableLiveData<List<IndicadorList>> euro = new MutableLiveData<>();
    public final MutableLiveData<List<IndicadorList>> uf = new MutableLiveData<>();
    public final MutableLiveData<List<IndicadorList>> ivp = new MutableLiveData<>();
    public final MutableLiveData<List<IndicadorList>> ipc = new MutableLiveData<>();
    public final MutableLiveData<List<IndicadorList>> utm = new MutableLiveData<>();
    public final MutableLiveData<List<IndicadorList>> imacec = new MutableLiveData<>();
    public final MutableLiveData<List<IndicadorList>> cobre = new MutableLiveData<>();
    public final MutableLiveData<List<IndicadorList>> desempleo = new MutableLiveData<>();
    public final MutableLiveData<List<IndicadorList>> bitcoin = new MutableLiveData<>();
    public final MutableLiveData<List<IndicadorList>> ipsa = new MutableLiveData<>();

    public MainRepository(IndicadoresClRemoteData indicadoresCl, FindicRemoteData findic) {
        this.indicadoresCl = indicadoresCl;
        this.findic = findic;
    }

    public void loadData() {
        fetchWithFallback(DOLAR, indicadoresCl.getDataDolar(), findic.getDataDolar(), dolar);
        fetchWithFallback(EURO, indicadoresCl.getDataEuro(), findic.getDataEuro(), euro);
        fetchWithFallback(UF, indicadoresCl.getDataUF(), findic.getDataUF(), uf);
        fetchFindic(IVP, findic.getDataIVP(), ivp);
        fetchWithFallback(IPC, indicadoresCl.getDataIPC(), findic.getDataIPC(), ipc);
        fetchWithFallback(UTM, indicadoresCl.getDataUTM(), findic.getDataUTM(), utm);
        fetchWithFallback(IMACEC, indicadoresCl.getDataIMACEC(), findic.getDataIMACEC(), imacec);
        fetchWithFallback(COBRE, indicadoresCl.getDataCobre(), findic.getDataLibraCobre(), cobre);
        fetchWithFallback(DESEMPLEO, indicadoresCl.getDataDesempleo(), findic.getDataDesempleo(), desempleo);
        fetchFindic(BITCOIN, findic.getDataBitcoin(), bitcoin);
        fetchFindic(IPSA, findic.getDataIPSA(), ipsa);
    }

    public void clearDisposable() {
        disposables.clear();
    }

    /** Fetches missing calendar years for a requested chart range and merges them into source caches. */
    public ArrayList<IndicadorList> loadHistoricalYears(String indicatorKey, int firstYear, int lastYear) {
        for (int year = firstYear; year <= lastYear; year++) {
            fetchHistoricalYear(indicatorKey, year);
        }
        return getCombinedCachedData(indicatorKey);
    }

    private void fetchHistoricalYear(String indicatorKey, int year) {
        if (hasIndicadoresClHistoricalEndpoint(indicatorKey)) {
            try {
                Observable<IndicadoresClData> request = getIndicadoresClHistoricalRequest(indicatorKey, year);
                ArrayList<IndicadorList> values = normalizeIndicadoresClData(request.blockingFirst());
                saveIndicatorData(indicatorKey, CACHE_SOURCE_INDICADORES_CL, values);
                return;
            } catch (RuntimeException error) {
                Log.w(TAG, "indicadores.cl historical data failed for " + indicatorKey + " " + year
                        + "; trying Findic", error);
            }
        }

        try {
            ArrayList<IndicadorList> values = normalizeFindicData(
                    findic.getDataForYear(getFindicCode(indicatorKey), String.valueOf(year)).blockingFirst());
            saveIndicatorData(indicatorKey, CACHE_SOURCE_FINDIC, values);
            if (getPreferencesData(indicatorKey, CACHE_SOURCE_INDICADORES_CL) != null) {
                mergeWithPrimaryCache(indicatorKey, values);
            }
        } catch (RuntimeException error) {
            Log.w(TAG, "Findic historical data unavailable for " + indicatorKey + " " + year, error);
        }
    }

    private boolean hasIndicadoresClHistoricalEndpoint(String indicatorKey) {
        return DOLAR.equals(indicatorKey) || UF.equals(indicatorKey) || UTM.equals(indicatorKey);
    }

    private Observable<IndicadoresClData> getIndicadoresClHistoricalRequest(String indicatorKey, int year) {
        String yearPath = String.valueOf(year);
        if (DOLAR.equals(indicatorKey)) {
            return indicadoresCl.getDolarForYear(yearPath);
        } else if (UF.equals(indicatorKey)) {
            return indicadoresCl.getUfForYear(yearPath);
        } else if (UTM.equals(indicatorKey)) {
            return indicadoresCl.getUtmForYear(yearPath);
        }
        throw new IllegalArgumentException("No annual indicadores.cl endpoint for " + indicatorKey);
    }

    private String getFindicCode(String indicatorKey) {
        if (COBRE.equals(indicatorKey)) {
            return "libra_cobre";
        }
        if (DESEMPLEO.equals(indicatorKey)) {
            return "tasa_desempleo";
        }
        return indicatorKey;
    }

    private ArrayList<IndicadorList> getCombinedCachedData(String indicatorKey) {
        ArrayList<IndicadorList> primary = getPreferencesData(indicatorKey, CACHE_SOURCE_INDICADORES_CL);
        ArrayList<IndicadorList> fallback = getPreferencesData(indicatorKey, CACHE_SOURCE_FINDIC);
        if (primary != null && fallback != null) {
            return mergeWithPrimaryCache(indicatorKey, fallback);
        }
        if (primary != null) {
            sharedPreferences.setActiveIndicatorSource(indicatorKey, CACHE_SOURCE_INDICADORES_CL);
            return primary;
        }
        if (fallback != null) {
            sharedPreferences.setActiveIndicatorSource(indicatorKey, CACHE_SOURCE_FINDIC);
            return fallback;
        }
        return getPreferencesData(indicatorKey, CACHE_SOURCE_MERGED);
    }

    private void fetchWithFallback(String indicatorKey, Observable<IndicadoresClData> primary,
                                   Observable<DataIndicador> fallback,
                                   MutableLiveData<List<IndicadorList>> liveData) {
        publishCachedData(indicatorKey, liveData);

        Observable<ArrayList<IndicadorList>> primaryRequest = primary
                .map(this::normalizeIndicadoresClData)
                .doOnNext(values -> saveIndicatorData(indicatorKey, CACHE_SOURCE_INDICADORES_CL, values));

        Observable<ArrayList<IndicadorList>> requestWithFallback = primaryRequest
                .onErrorResumeNext(primaryError -> {
                    Log.w(TAG, "indicadores.cl failed for " + indicatorKey + "; trying Findic", primaryError);
                    return fallback
                            .map(this::normalizeFindicData)
                            .doOnNext(values -> saveIndicatorData(indicatorKey, CACHE_SOURCE_FINDIC, values))
                            .map(values -> mergeWithPrimaryCache(indicatorKey, values));
                });

        subscribe(indicatorKey, requestWithFallback, liveData);
    }

    private void fetchFindic(String indicatorKey, Observable<DataIndicador> request,
                             MutableLiveData<List<IndicadorList>> liveData) {
        publishCachedData(indicatorKey, liveData);
        Observable<ArrayList<IndicadorList>> normalizedRequest = request
                .map(this::normalizeFindicData)
                .doOnNext(values -> saveIndicatorData(indicatorKey, CACHE_SOURCE_FINDIC, values));
        subscribe(indicatorKey, normalizedRequest, liveData);
    }

    private void subscribe(String indicatorKey, Observable<ArrayList<IndicadorList>> request,
                           MutableLiveData<List<IndicadorList>> liveData) {
        Disposable disposable = request
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(liveData::setValue,
                        error -> Log.e(TAG, "All providers failed for " + indicatorKey, error));
        disposables.add(disposable);
    }

    private void publishCachedData(String indicatorKey, MutableLiveData<List<IndicadorList>> liveData) {
        ArrayList<IndicadorList> cached = getPreferencesData(indicatorKey, CACHE_SOURCE_INDICADORES_CL);
        String source = CACHE_SOURCE_INDICADORES_CL;
        if (cached == null) {
            cached = getPreferencesData(indicatorKey, CACHE_SOURCE_MERGED);
            source = CACHE_SOURCE_MERGED;
        }
        if (cached == null) {
            cached = getPreferencesData(indicatorKey, CACHE_SOURCE_FINDIC);
            source = CACHE_SOURCE_FINDIC;
        }
        if (cached == null) {
            cached = getPreferencesData(indicatorKey, CACHE_SOURCE_LEGACY);
            source = CACHE_SOURCE_LEGACY;
        }

        // Older app versions saved data under the indicator name without a provider suffix.
        if (cached == null) {
            cached = getPreferencesData(indicatorKey);
            if (cached != null) {
                sharedPreferences.setIndicadorValues(indicatorKey, CACHE_SOURCE_LEGACY, cached);
                source = CACHE_SOURCE_LEGACY;
            }
        }
        if (cached != null && !cached.isEmpty()) {
            sharedPreferences.setActiveIndicatorSource(indicatorKey, source);
            liveData.setValue(cached);
        }
    }

    private void saveIndicatorData(String indicatorKey, String source, ArrayList<IndicadorList> values) {
        ArrayList<IndicadorList> existing = getPreferencesData(indicatorKey, source);
        ArrayList<IndicadorList> merged = mergeSeriesByDate(existing, values);
        sharedPreferences.setIndicadorValues(indicatorKey, source, merged);
    }

    private ArrayList<IndicadorList> mergeWithPrimaryCache(String indicatorKey,
                                                            ArrayList<IndicadorList> fallbackValues) {
        ArrayList<IndicadorList> primaryValues =
                getPreferencesData(indicatorKey, CACHE_SOURCE_INDICADORES_CL);
        if (primaryValues == null || primaryValues.isEmpty()) {
            return fallbackValues;
        }

        // For overlapping dates, prefer the provider response that succeeded for this refresh.
        ArrayList<IndicadorList> mergedValues = mergeSeriesByDate(primaryValues, fallbackValues);
        saveIndicatorData(indicatorKey, CACHE_SOURCE_MERGED, mergedValues);
        return mergedValues;
    }

    private ArrayList<IndicadorList> mergeSeriesByDate(List<IndicadorList> existing,
                                                       List<IndicadorList> incoming) {
        java.util.Map<String, IndicadorList> valuesByDate = new java.util.HashMap<>();
        if (existing != null) {
            for (IndicadorList value : existing) {
                if (value != null && value.getFecha() != null) {
                    valuesByDate.put(value.getFecha(), value);
                }
            }
        }
        if (incoming != null) {
            for (IndicadorList value : incoming) {
                if (value != null && value.getFecha() != null) {
                    valuesByDate.put(value.getFecha(), value);
                }
            }
        }
        ArrayList<IndicadorList> mergedValues = new ArrayList<>(valuesByDate.values());
        return validateAndSort(mergedValues);
    }

    private ArrayList<IndicadorList> normalizeIndicadoresClData(IndicadoresClData response) {
        if (response == null || response.getSerie() == null || response.getSerie().isEmpty()) {
            throw new IllegalStateException("indicadores.cl returned an empty series");
        }

        ArrayList<IndicadorList> normalized = new ArrayList<>();
        for (IndicadoresClSerieItem item : response.getSerie()) {
            if (item == null) {
                continue;
            }
            String date = item.getFecha() != null ? item.getFecha() : item.getMes();
            String value = item.getValor() != null ? item.getValor() : item.getVariacionMensual();
            addNormalizedItem(normalized, value, date);
        }
        return validateAndSort(normalized);
    }

    private ArrayList<IndicadorList> normalizeFindicData(DataIndicador response) {
        if (response == null || response.getSerie() == null || response.getSerie().isEmpty()) {
            throw new IllegalStateException("Findic returned an empty series");
        }

        ArrayList<IndicadorList> normalized = new ArrayList<>();
        for (IndicadorList item : response.getSerie()) {
            if (item != null) {
                addNormalizedItem(normalized, item.getValor(), item.getFecha());
            }
        }
        return validateAndSort(normalized);
    }

    private void addNormalizedItem(ArrayList<IndicadorList> result, String value, String date) {
        if (value == null || date == null || value.trim().isEmpty() || date.trim().isEmpty()) {
            return;
        }
        Float.parseFloat(value);
        result.add(new IndicadorList(value, normalizeDate(date)));
    }

    private ArrayList<IndicadorList> validateAndSort(ArrayList<IndicadorList> values) {
        if (values.isEmpty()) {
            throw new IllegalStateException("Provider returned no valid observations");
        }
        Collections.sort(values, Comparator.comparing(IndicadorList::getFecha).reversed());
        return values;
    }

    private String normalizeDate(String date) {
        String normalizedDate = date.trim();
        if (normalizedDate.matches("\\d{4}-\\d{2}")) {
            normalizedDate += "-01";
        }
        if (normalizedDate.matches("\\d{4}-\\d{2}-\\d{2}")) {
            return LocalDate.parse(normalizedDate).atStartOfDay(CHILE_ZONE).toInstant().toString();
        }
        // Preserve timestamps from existing provider formats after validating them.
        Instant.parse(normalizedDate);
        return normalizedDate;
    }

    private ArrayList<IndicadorList> getPreferencesData(String indicatorKey, String source) {
        return sharedPreferences.getIndicadorValues(indicatorKey, source);
    }

    private ArrayList<IndicadorList> getPreferencesData(String indicatorKey) {
        String jsonString = sharedPreferences.getDataByName(indicatorKey);
        if (jsonString == null || jsonString.isEmpty()) {
            return null;
        }
        try {
            com.google.gson.reflect.TypeToken<ArrayList<IndicadorList>> typeToken =
                    new com.google.gson.reflect.TypeToken<ArrayList<IndicadorList>>() {};
            return new com.google.gson.Gson().fromJson(jsonString, typeToken.getType());
        } catch (Exception error) {
            Log.w(TAG, "Unable to read legacy cache for " + indicatorKey, error);
            return null;
        }
    }
}
