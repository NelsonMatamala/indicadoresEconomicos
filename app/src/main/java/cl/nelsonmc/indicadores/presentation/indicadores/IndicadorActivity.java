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
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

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

import javax.inject.Inject;

import cl.nelsonmc.indicadores.BaseApplication;
import cl.nelsonmc.indicadores.R;
import cl.nelsonmc.indicadores.common.BaseActivity;
import cl.nelsonmc.indicadores.common.Utils;
import cl.nelsonmc.indicadores.presentation.indicadores.calculadora.CalcularFragment;
import cl.nelsonmc.indicadores.presentation.indicadores.lista.ListaFragment;
import cl.nelsonmc.indicadores.domain.model.IndicadorList;
import cl.nelsonmc.indicadores.domain.repository.FindicRemoteData;
import cl.nelsonmc.indicadores.domain.repository.IndicadoresClRemoteData;
import cl.nelsonmc.indicadores.domain.repository.MainRepository;

public class IndicadorActivity extends BaseActivity {

    private static final int RANGE_ONE_MONTH = 1;
    private static final int RANGE_SIX_MONTHS = 6;
    private static final int RANGE_ONE_YEAR = 12;
    private static final int RANGE_TWO_YEARS = 24;
    private static final ZoneId CHILE_ZONE = ZoneId.of("America/Santiago");

    private ArrayList<IndicadorList> indicadorList;
    private final ArrayList<String> dateList = new ArrayList<>();
    private String dataType;
    private final Utils utils = new Utils();
    private ExecutorService dataExecutor;
    private MainRepository historyRepository;
    private LinearLayout chartRangeSelector;
    private int selectedRangeMonths;
    private int rangeRequestId;

    @Inject
    FindicRemoteData findicClient;
    @Inject
    IndicadoresClRemoteData indicadoresClClient;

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

        ((BaseApplication) getApplication()).getRetrofitComponent().inject(this);
        historyRepository = new MainRepository(indicadoresClClient, findicClient);
        configureChartRangeSelector();

        String cachedJson = sharedPreferences.getIndicatorDataByName(dataType);
        dataExecutor = Executors.newSingleThreadExecutor();
        dataExecutor.execute(() -> {
            final ArrayList<IndicadorList> allValues;
            final ArrayList<IndicadorList> valuesThroughToday;
            final PreparedChartData chartData;
            final int initialRangeMonths = selectedRangeMonths;
            final int displayRangeMonths;
            try {
                ArrayList<IndicadorList> parsedValues = parseAndValidateIndicatorValues(cachedJson);
                allValues = parsedValues.isEmpty() ? parsedValues
                        : ensureRangeCoverage(parsedValues, initialRangeMonths);
                valuesThroughToday = filterThroughToday(allValues);
                displayRangeMonths = getLargestCoveredRange(valuesThroughToday, initialRangeMonths);
                chartData = valuesThroughToday.isEmpty() ? null : prepareChartData(valuesThroughToday,
                        displayRangeMonths > 0 ? displayRangeMonths : initialRangeMonths);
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
                if (valuesThroughToday.isEmpty() || chartData == null) {
                    finish();
                    return;
                }

                indicadorList = allValues;
                selectedRangeMonths = displayRangeMonths > 0 ? displayRangeMonths : initialRangeMonths;
                selectRangeButton(selectedRangeMonths);
                if (indicatorValue != null) {
                    indicatorValue.setText(utils.decimalFormat(valuesThroughToday.get(0).getValor()));
                }

                Bundle datos = new Bundle();
                datos.putString(DATAYPE, dataType);
                datos.putSerializable(INDICATOR, valuesThroughToday.get(0));
                Fragment calcularFragment = new CalcularFragment();
                calcularFragment.setArguments(datos);
                getSupportFragmentManager().beginTransaction()
                        .replace(R.id.fragment_container, calcularFragment)
                        .commit();

                createGraph(chartData);
                setRangeButtonsEnabled(true);
            });
        });
    }

    private void configureChartRangeSelector() {
        chartRangeSelector = findViewById(R.id.chartRangeSelector);
        boolean monthly = isMonthlyIndicator();
        View oneMonth = findViewById(R.id.rangeOneMonthOption);
        View twoYears = findViewById(R.id.rangeTwoYearsOption);
        View dividerOneToSix = findViewById(R.id.rangeDividerOneToSix);
        View dividerSixToYear = findViewById(R.id.rangeDividerSixToYear);
        View dividerYearToTwoYears = findViewById(R.id.rangeDividerYearToTwoYears);
        oneMonth.setVisibility(monthly ? View.GONE : View.VISIBLE);
        twoYears.setVisibility(monthly ? View.VISIBLE : View.GONE);
        dividerOneToSix.setVisibility(monthly ? View.GONE : View.VISIBLE);
        dividerSixToYear.setVisibility(View.VISIBLE);
        dividerYearToTwoYears.setVisibility(monthly ? View.VISIBLE : View.GONE);

        bindRangeOption(oneMonth, RANGE_ONE_MONTH);
        bindRangeOption(findViewById(R.id.rangeSixMonthsOption), RANGE_SIX_MONTHS);
        bindRangeOption(findViewById(R.id.rangeOneYearOption), RANGE_ONE_YEAR);
        bindRangeOption(twoYears, RANGE_TWO_YEARS);

        selectedRangeMonths = monthly ? RANGE_ONE_YEAR : RANGE_SIX_MONTHS;
        selectRangeButton(selectedRangeMonths);
        setRangeButtonsEnabled(false);
    }

    private void bindRangeOption(View option, int rangeMonths) {
        option.setOnClickListener(view -> {
            if (view.isEnabled() && indicadorList != null && !indicadorList.isEmpty()
                    && rangeMonths != selectedRangeMonths) {
                loadChartRange(rangeMonths);
            }
        });
    }

    private void setRangeButtonsEnabled(boolean enabled) {
        if (chartRangeSelector == null) {
            return;
        }
        int[] optionIds = {
                R.id.rangeOneMonthOption,
                R.id.rangeSixMonthsOption,
                R.id.rangeOneYearOption,
                R.id.rangeTwoYearsOption
        };
        for (int optionId : optionIds) {
            View option = chartRangeSelector.findViewById(optionId);
            if (option != null) {
                option.setEnabled(enabled);
                option.setAlpha(enabled ? 1f : 0.65f);
            }
        }
    }

    private void selectRangeButton(int rangeMonths) {
        if (chartRangeSelector == null) {
            return;
        }
        setRangeOptionState(R.id.rangeOneMonth, R.id.rangeOneMonthUnderline, rangeMonths == RANGE_ONE_MONTH);
        setRangeOptionState(R.id.rangeSixMonths, R.id.rangeSixMonthsUnderline, rangeMonths == RANGE_SIX_MONTHS);
        setRangeOptionState(R.id.rangeOneYear, R.id.rangeOneYearUnderline, rangeMonths == RANGE_ONE_YEAR);
        setRangeOptionState(R.id.rangeTwoYears, R.id.rangeTwoYearsUnderline, rangeMonths == RANGE_TWO_YEARS);
    }

    private void setRangeOptionState(int textId, int underlineId, boolean selected) {
        TextView label = chartRangeSelector.findViewById(textId);
        View underline = chartRangeSelector.findViewById(underlineId);
        label.setTextColor(ContextCompat.getColor(this,
                selected ? R.color.colorAccent : R.color.colorCirculoPeso));
        underline.setVisibility(selected ? View.VISIBLE : View.GONE);
    }

    private void loadChartRange(int requestedRangeMonths) {
        int previousRange = selectedRangeMonths;
        int requestId = ++rangeRequestId;
        selectRangeButton(requestedRangeMonths);
        setRangeButtonsEnabled(false);
        findViewById(R.id.chartLoadingIndicator).setVisibility(View.VISIBLE);

        ArrayList<IndicadorList> cachedValues = new ArrayList<>(indicadorList);
        dataExecutor.execute(() -> {
            final ArrayList<IndicadorList> expandedValues;
            final ArrayList<IndicadorList> valuesThroughToday;
            final PreparedChartData chartData;
            try {
                expandedValues = ensureRangeCoverage(cachedValues, requestedRangeMonths);
                valuesThroughToday = filterThroughToday(expandedValues);
                chartData = hasRangeCoverage(valuesThroughToday, requestedRangeMonths)
                        ? prepareChartData(valuesThroughToday, requestedRangeMonths) : null;
            } catch (RuntimeException error) {
                runOnUiThread(() -> finishRangeRequest(requestId, previousRange, requestedRangeMonths, null));
                return;
            }

            runOnUiThread(() -> finishRangeRequest(requestId, previousRange, requestedRangeMonths,
                    chartData == null ? null : new RangeResult(expandedValues, chartData)));
        });
    }

    private void finishRangeRequest(int requestId, int previousRange, int requestedRange, RangeResult result) {
        if (isFinishing() || isDestroyed() || requestId != rangeRequestId) {
            return;
        }
        findViewById(R.id.chartLoadingIndicator).setVisibility(View.GONE);
        if (result == null) {
            selectRangeButton(previousRange);
            setRangeButtonsEnabled(true);
            Toast.makeText(this, R.string.chart_range_unavailable, Toast.LENGTH_SHORT).show();
            return;
        }

        indicadorList = result.values;
        selectedRangeMonths = requestedRange;
        selectRangeButton(selectedRangeMonths);
        createGraph(result.chartData);
        setRangeButtonsEnabled(true);
    }

    private ArrayList<IndicadorList> ensureRangeCoverage(ArrayList<IndicadorList> values,
                                                          int rangeMonths) {
        ArrayList<IndicadorList> valuesThroughToday = filterThroughToday(values);
        if (valuesThroughToday.isEmpty() || hasRangeCoverage(valuesThroughToday, rangeMonths)) {
            return values;
        }
        LocalDate latestDate = toChileLocalDate(valuesThroughToday.get(0).getFecha());
        LocalDate firstDate = latestDate.minusMonths(rangeMonths);
        ArrayList<IndicadorList> expandedValues = historyRepository.loadHistoricalYears(
                dataType, firstDate.getYear(), latestDate.getYear());
        return expandedValues == null || expandedValues.isEmpty() ? values : expandedValues;
    }

    private ArrayList<IndicadorList> filterThroughToday(ArrayList<IndicadorList> values) {
        ArrayList<IndicadorList> displayedValues = new ArrayList<>();
        if (values == null) {
            return displayedValues;
        }
        LocalDate today = LocalDate.now(CHILE_ZONE);
        for (IndicadorList value : values) {
            if (value != null && !toChileLocalDate(value.getFecha()).isAfter(today)) {
                displayedValues.add(value);
            }
        }
        return displayedValues;
    }

    private boolean hasRangeCoverage(ArrayList<IndicadorList> values, int rangeMonths) {
        if (values == null || values.isEmpty()) {
            return false;
        }
        LocalDate latestDate = toChileLocalDate(values.get(0).getFecha());
        LocalDate earliestDate = toChileLocalDate(values.get(values.size() - 1).getFecha());
        return !earliestDate.isAfter(latestDate.minusMonths(rangeMonths));
    }

    private int getLargestCoveredRange(ArrayList<IndicadorList> values, int maximumRangeMonths) {
        int[] ranges = isMonthlyIndicator()
                ? new int[]{RANGE_TWO_YEARS, RANGE_ONE_YEAR, RANGE_SIX_MONTHS}
                : new int[]{RANGE_ONE_YEAR, RANGE_SIX_MONTHS, RANGE_ONE_MONTH};
        for (int range : ranges) {
            if (range <= maximumRangeMonths && hasRangeCoverage(values, range)) {
                return range;
            }
        }
        return values == null || values.isEmpty() ? -1
                : (isMonthlyIndicator() ? RANGE_SIX_MONTHS : RANGE_ONE_MONTH);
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

    private PreparedChartData prepareChartData(ArrayList<IndicadorList> allValues, int rangeInMonths) {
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
        return ZonedDateTime.ofInstant(Instant.parse(instantString), CHILE_ZONE)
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
        if (chartData.entries.size() == 1) {
            lineDataSet.setDrawCircles(true);
            lineDataSet.setCircleRadius(3f);
            lineDataSet.setCircleColor(Color.BLUE);
        }
        Legend legend = lineChart.getLegend();
        legend.setEnabled(false);
        lineDataSet.setDrawCircles(false);
        lineDataSet.setDrawHighlightIndicators(true);
        dataSets.add(lineDataSet);

        LineData data = new LineData(dataSets);
        lineChart.setData(data);
        lineChart.fitScreen();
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

    private static class RangeResult {
        private final ArrayList<IndicadorList> values;
        private final PreparedChartData chartData;

        private RangeResult(ArrayList<IndicadorList> values, PreparedChartData chartData) {
            this.values = values;
            this.chartData = chartData;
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
