package cl.nelsonmc.indicadores.presentation.indicadores;

import static cl.nelsonmc.indicadores.BaseApplication.sharedPreferences;
import static cl.nelsonmc.indicadores.common.Constants.DATAYPE;
import static cl.nelsonmc.indicadores.common.Constants.INDICATOR;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import android.graphics.Color;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.github.mikephil.charting.interfaces.datasets.ILineDataSet;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import org.threeten.bp.Instant;
import org.threeten.bp.LocalDate;
import org.threeten.bp.ZoneId;
import org.threeten.bp.ZonedDateTime;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import cl.nelsonmc.indicadores.R;
import cl.nelsonmc.indicadores.common.BaseActivity;
import cl.nelsonmc.indicadores.common.Utils;
import cl.nelsonmc.indicadores.presentation.indicadores.calculadora.CalcularFragment;
import cl.nelsonmc.indicadores.presentation.indicadores.lista.ListaFragment;
import cl.nelsonmc.indicadores.domain.model.IndicadorList;

public class IndicadorActivity extends BaseActivity {

    private ArrayList<IndicadorList> indicadorList;
    private final ArrayList<String> dateList = new ArrayList<>();
    private String dataType;
    private final Utils utils = new Utils();
    private ExecutorService dataExecutor;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_indicador);
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        Objects.requireNonNull(getSupportActionBar()).setDisplayHomeAsUpEnabled(true);
        ViewCompat.setOnApplyWindowInsetsListener(toolbar, (v, insets) -> {
            int top = insets.getInsets(WindowInsetsCompat.Type.systemBars()).top;
            v.setPadding(v.getPaddingLeft(), top, v.getPaddingRight(), v.getPaddingBottom());
            return WindowInsetsCompat.CONSUMED;
        });
        TextView indicatorValue = findViewById(R.id.txtValue);
        BottomNavigationView bottomNav = findViewById(R.id.navigator_bottom);
        bottomNav.setOnNavigationItemSelectedListener( bottomListener );

        Bundle extras   = getIntent().getExtras();
        dataType = extras != null ? extras.getString(DATAYPE) : null;
        if (dataType == null || dataType.trim().isEmpty()) {
            finish();
            return;
        }
        Objects.requireNonNull(getSupportActionBar()).setTitle(dataType.toUpperCase());

        String cachedJson = sharedPreferences.getIndicatorDataByName(dataType);
        dataExecutor = Executors.newSingleThreadExecutor();
        dataExecutor.execute(() -> {
            final ArrayList<IndicadorList> values;
            final PreparedChartData chartData;
            try {
                values = parseAndValidateIndicatorValues(cachedJson);
                chartData = values.isEmpty() ? null : prepareChartData(values);
            } catch (RuntimeException error) {
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        finish();
                    }
                });
                return;
            }

            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                if (values.isEmpty() || chartData == null) {
                    finish();
                    return;
                }

                indicadorList = values;
                if (indicatorValue != null) {
                    indicatorValue.setText(utils.decimalFormat(indicadorList.get(0).getValor()));
                }

                Bundle datos = new Bundle();
                datos.putString(DATAYPE, dataType);
                datos.putSerializable(INDICATOR, indicadorList.get(0));
                Fragment calcularFragment = new CalcularFragment();
                calcularFragment.setArguments(datos);
                getSupportFragmentManager().beginTransaction()
                        .replace(R.id.fragment_container, calcularFragment)
                        .commit();

                createGraph(chartData);
            });
        });
    }

    private ArrayList<IndicadorList> parseAndValidateIndicatorValues(String json) {
        ArrayList<IndicadorList> validValues = new ArrayList<>();
        if (json == null || json.trim().isEmpty()) {
            return validValues;
        }

        try {
            Type type = new TypeToken<ArrayList<IndicadorList>>() {}.getType();
            ArrayList<IndicadorList> values = new Gson().fromJson(json, type);
            if (values == null) {
                return validValues;
            }
            for (IndicadorList value : values) {
            if (value == null || value.getValor() == null || value.getFecha() == null) {
                continue;
            }
            try {
                Float.parseFloat(value.getValor());
                utils.dateUtcToString(value.getFecha());
                validValues.add(value);
            } catch (RuntimeException ignored) {
                // Ignore malformed cached observations rather than crashing the detail screen.
            }
            }
        } catch (RuntimeException ignored) {
            return validValues;
        }

        Collections.sort(validValues, (left, right) ->
                Instant.parse(right.getFecha()).compareTo(Instant.parse(left.getFecha())));
        return validValues;
    }

    private PreparedChartData prepareChartData(ArrayList<IndicadorList> allValues) {
        int rangeInMonths = isMonthlyIndicator() ? 12 : 6;
        LocalDate lastDate = toChileLocalDate(allValues.get(0).getFecha());
        LocalDate rangeStart = lastDate.minusMonths(rangeInMonths);

        ArrayList<IndicadorList> visibleValues = new ArrayList<>();
        for (IndicadorList value : allValues) {
            LocalDate valueDate = toChileLocalDate(value.getFecha());
            if (!valueDate.isBefore(rangeStart)) {
                visibleValues.add(value);
            } else {
                // The source list is newest-first, so the remaining records are outside the chart window.
                break;
            }
        }

        ArrayList<Entry> entries = new ArrayList<>();
        ArrayList<String> dates = new ArrayList<>();
        int xIndex = 0;
        for (int i = visibleValues.size() - 1; i >= 0; i--) {
            IndicadorList value = visibleValues.get(i);
            entries.add(new Entry(xIndex++, Float.parseFloat(value.getValor())));
            dates.add(utils.dateUtcToShortString(value.getFecha()));
        }
        return new PreparedChartData(entries, dates);
    }

    private LocalDate toChileLocalDate(String instantString) {
        return ZonedDateTime.ofInstant(Instant.parse(instantString), ZoneId.of("America/Santiago"))
                .toLocalDate();
    }

    private boolean isMonthlyIndicator() {
        return "utm".equals(dataType) || "ipc".equals(dataType)
                || "imacec".equals(dataType) || "desempleo".equals(dataType);
    }

    private void createGraph(PreparedChartData chartData) {
        dateList.clear();
        dateList.addAll(chartData.dates);
        LineChart lineChart = findViewById(R.id.reportingChart);
        lineChart.setTouchEnabled(true);
        lineChart.setPinchZoom(true);
        lineChart.getAxisRight().setEnabled(false);
        lineChart.getDescription().setText("");
        lineChart.setExtraBottomOffset(15f);

        XAxis xAxis = lineChart.getXAxis();
        xAxis.setEnabled(true);
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);
        xAxis.setLabelRotationAngle(30f);
        xAxis.setLabelCount(Math.min(6, chartData.entries.size()), false);
        xAxis.setTextColor(ContextCompat.getColor(this, R.color.colorFontValor));
        lineChart.getAxisLeft().setTextColor(ContextCompat.getColor(this, R.color.colorFontValor));
        xAxis.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                int index = (int) value;
                if (index >= 0 && index < dateList.size()) {
                    return dateList.get(index);
                }
                return "";
            }
        });

        LineDataSet lineDataSet = new LineDataSet(chartData.entries, "Valores");
        ArrayList<ILineDataSet> dataSets = new ArrayList<>();

        lineDataSet.setLineWidth(2f);
        lineDataSet.setColor(Color.BLUE);
        lineDataSet.setDrawValues(false);  //quita los numeros amontonados arriba
        lineDataSet.setMode(chartData.entries.size() > 120
                ? LineDataSet.Mode.LINEAR : LineDataSet.Mode.CUBIC_BEZIER);
        lineDataSet.setCubicIntensity(0.2f);
        lineDataSet.setDrawFilled(true);
        lineDataSet.setFillDrawable(getResources().getDrawable(R.drawable.gradient_graph));
        lineDataSet.setFillAlpha(80);
        Legend legend = lineChart.getLegend();
        legend.setEnabled(false);
        lineDataSet.setDrawCircles(false);
        lineDataSet.setDrawHighlightIndicators(true);
        dataSets.add(lineDataSet);

        LineData data = new LineData(dataSets);
        lineChart.setData(data);
        CustomMarkerView markerView = new CustomMarkerView(this, dateList);
        markerView.setChartView(lineChart);
        lineChart.setMarker(markerView);
        ProgressBar loadingIndicator = findViewById(R.id.chartLoadingIndicator);
        loadingIndicator.setVisibility(View.GONE);
        lineChart.setVisibility(View.VISIBLE);
        lineChart.invalidate();
    }

    private static class PreparedChartData {
        private final ArrayList<Entry> entries;
        private final ArrayList<String> dates;

        private PreparedChartData(ArrayList<Entry> entries, ArrayList<String> dates) {
            this.entries = entries;
            this.dates = dates;
        }
    }

    private BottomNavigationView.OnNavigationItemSelectedListener bottomListener = new BottomNavigationView.OnNavigationItemSelectedListener() {
        @Override
        public boolean onNavigationItemSelected(@NonNull MenuItem menuItem) {
            if (indicadorList == null || indicadorList.isEmpty()) {
                return false;
            }

            Fragment selectedFragment;
            Bundle datos;
            int id = menuItem.getItemId();

            if (id == R.id.calcular) {
                datos = new Bundle();
                datos.putString(DATAYPE, dataType);
                datos.putSerializable(INDICATOR, indicadorList.get(0));
                selectedFragment = new CalcularFragment();
                selectedFragment.setArguments(datos);

            } else if (id == R.id.lista) {
                datos = new Bundle();
                datos.putSerializable("arrayList", indicadorList);
                datos.putString(DATAYPE, dataType);
                selectedFragment = new ListaFragment();
                selectedFragment.setArguments(datos);

            } else {
                selectedFragment = new CalcularFragment();
            }

            getSupportFragmentManager().beginTransaction().replace(R.id.fragment_container,selectedFragment).commit();
            return true;
        }
    };

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finishAfterTransition();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onDestroy() {
        if (dataExecutor != null) {
            dataExecutor.shutdownNow();
        }
        super.onDestroy();
    }

}
