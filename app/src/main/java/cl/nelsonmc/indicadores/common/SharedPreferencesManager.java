package cl.nelsonmc.indicadores.common;

import static cl.nelsonmc.indicadores.common.Constants.MODE_UI;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.gson.Gson;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.lang.reflect.Type;

import cl.nelsonmc.indicadores.domain.model.IndicadorList;

public class SharedPreferencesManager {
    private static SharedPreferencesManager instance;
    private static final String APP_DATA = "APP_DATA";
    private final SharedPreferences preferences;

    public static SharedPreferencesManager getInstance(Context context) {
        if(instance == null)
            instance = new SharedPreferencesManager(context.getApplicationContext());
        return instance;
    }

    private SharedPreferencesManager(Context context) {
        preferences = context.getSharedPreferences(APP_DATA, Context.MODE_PRIVATE);
    }


    public String getDataByName(String name) {
        return preferences.getString(name , "");
    }

    public String getIndicatorDataByName(String indicator) {
        String activeSource = preferences.getString(activeSourceKey(indicator), "");
        if (!activeSource.isEmpty()) {
            String activeData = getDataByName(cacheKey(indicator, activeSource));
            if (!activeData.isEmpty()) {
                return activeData;
            }
        }

        List<String> sources = Arrays.asList(
                Constants.CACHE_SOURCE_INDICADORES_CL,
                Constants.CACHE_SOURCE_FINDIC,
                Constants.CACHE_SOURCE_MERGED,
                Constants.CACHE_SOURCE_LEGACY
        );
        for (String source : sources) {
            String data = getDataByName(cacheKey(indicator, source));
            if (!data.isEmpty()) {
                return data;
            }
        }
        return getDataByName(indicator);
    }

    public ArrayList<IndicadorList> getIndicatorValuesByName(String indicator) {
        String data = getIndicatorDataByName(indicator);
        if (data.isEmpty()) {
            return null;
        }
        try {
            Type type = new com.google.gson.reflect.TypeToken<ArrayList<IndicadorList>>() {}.getType();
            return new Gson().fromJson(data, type);
        } catch (Exception error) {
            return null;
        }
    }

    public void setUIMode(String newValue) {
        preferences.edit().putString(MODE_UI, newValue).apply();
    }

    public void setIndicadorValues(String name, ArrayList<IndicadorList> newValue) {
        Gson gson = new Gson();
        String jsonData = gson.toJson(newValue);
        preferences.edit().putString(name, jsonData).apply();
    }

    public void setIndicadorValues(String name, String source, ArrayList<IndicadorList> newValue) {
        Gson gson = new Gson();
        preferences.edit()
                .putString(cacheKey(name, source), gson.toJson(newValue))
                .putString(activeSourceKey(name), source)
                .apply();
    }

    public void setActiveIndicatorSource(String name, String source) {
        preferences.edit().putString(activeSourceKey(name), source).apply();
    }

    public String getActiveIndicatorSource(String name) {
        return preferences.getString(activeSourceKey(name), "");
    }

    public ArrayList<IndicadorList> getIndicadorValues(String name, String source) {
        String data = getDataByName(cacheKey(name, source));
        if (data.isEmpty()) {
            return null;
        }
        try {
            java.lang.reflect.Type type = new com.google.gson.reflect.TypeToken<ArrayList<IndicadorList>>() {}.getType();
            return new Gson().fromJson(data, type);
        } catch (Exception error) {
            return null;
        }
    }

    private String cacheKey(String indicator, String source) {
        return indicator + "_cache_" + source;
    }

    private String activeSourceKey(String indicator) {
        return indicator + "_active_source";
    }
}
