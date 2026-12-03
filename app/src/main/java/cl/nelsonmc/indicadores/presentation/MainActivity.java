package cl.nelsonmc.indicadores.presentation;

import static cl.nelsonmc.indicadores.BaseApplication.sharedPreferences;
import static cl.nelsonmc.indicadores.common.Constants.DARKMODE;
import static cl.nelsonmc.indicadores.common.Constants.DATAYPE;
import static cl.nelsonmc.indicadores.common.Constants.LIGHTMODE;
import static cl.nelsonmc.indicadores.common.Constants.MODE_UI;
import static cl.nelsonmc.indicadores.common.Constants.PREDETERMINADO;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.widget.Toolbar;
import androidx.lifecycle.ViewModelProvider;

import android.app.ActivityOptions;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.RadioGroup;

import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.MobileAds;
import com.google.android.material.appbar.CollapsingToolbarLayout;
import com.google.android.material.bottomsheet.BottomSheetDialog;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.List;


import cl.nelsonmc.indicadores.R;
import cl.nelsonmc.indicadores.databinding.ActivityMainBinding;
import cl.nelsonmc.indicadores.presentation.indicadores.IndicadorActivity;
import cl.nelsonmc.indicadores.common.BaseActivity;
import cl.nelsonmc.indicadores.common.Utils;
import cl.nelsonmc.indicadores.domain.model.IndicadorList;

public class MainActivity extends BaseActivity {
    private MainActivityModelView viewModel;
    private BottomSheetDialog bottomSheetDialog;
    private ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        setTheme(R.style.AppTheme);
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        setUpView();

        viewModel = new ViewModelProvider(this).get(MainActivityModelView.class);

        viewModel.getDolarListObserver().observe(this, serieIndicador -> {
            if (hasValidLatest(serieIndicador)) {
                binding.nScroll.fechaDolarTextView.setText(viewModel.dateUtcToString(serieIndicador.get(0).getFecha()));
                binding.nScroll.valorDolarTextView.setText(viewModel.decimalFormat(serieIndicador.get(0).getValor()));
                updateTrend(serieIndicador, binding.nScroll.trendingDolar);
            }
            binding.swipeRefresh.setRefreshing(false);
        });

        viewModel.getEuroListObserver().observe(this, serieIndicador -> {
            if (hasValidLatest(serieIndicador)) {
                binding.nScroll.fechaEuroTextView.setText(viewModel.dateUtcToString(serieIndicador.get(0).getFecha()));
                binding.nScroll.valorEuroTextView.setText(viewModel.decimalFormat(serieIndicador.get(0).getValor()));
                updateTrend(serieIndicador, binding.nScroll.trendingEuro);
            }
            binding.swipeRefresh.setRefreshing(false);
        });

        viewModel.getUFListObserver().observe(this, serieIndicador -> {
            if (hasValidLatest(serieIndicador)) {
                binding.nScroll.fechaUFTextView.setText(viewModel.dateUtcToString(serieIndicador.get(0).getFecha()));
                binding.nScroll.valorUFTextView.setText(viewModel.decimalFormat(serieIndicador.get(0).getValor()));
                updateTrend(serieIndicador, binding.nScroll.trendingUF);
            }
            binding.swipeRefresh.setRefreshing(false);
        });

        viewModel.getIVPListObserver().observe(this, serieIndicador -> {
            if (hasValidLatest(serieIndicador)) {
                binding.nScroll.fechaIVPTextView.setText(viewModel.dateUtcToString(serieIndicador.get(0).getFecha()));
                binding.nScroll.valorIVPTextView.setText(viewModel.decimalFormat(serieIndicador.get(0).getValor()));
                updateTrend(serieIndicador, binding.nScroll.trendingIVP);
            }
            binding.swipeRefresh.setRefreshing(false);
        });

        viewModel.getIPCListObserver().observe(this, serieIndicador -> {
            if (hasValidLatest(serieIndicador)) {
                binding.nScroll.fechaIPCTextView.setText(viewModel.dateUtcToString(serieIndicador.get(0).getFecha()));
                binding.nScroll.valorIPCTextView.setText(viewModel.decimalFormat(serieIndicador.get(0).getValor()));
                updateTrend(serieIndicador, binding.nScroll.trendingIPC);
            }
            binding.swipeRefresh.setRefreshing(false);
        });

        viewModel.getUTMListObserver().observe(this, serieIndicador -> {
            if (hasValidLatest(serieIndicador)) {
                binding.nScroll.fechaUTMTextView.setText(viewModel.dateUtcToString(serieIndicador.get(0).getFecha()));
                binding.nScroll.valorUTMTextView.setText(viewModel.decimalFormat(serieIndicador.get(0).getValor()));
                updateTrend(serieIndicador, binding.nScroll.trendingUTM);
            }
            binding.swipeRefresh.setRefreshing(false);
        });

        viewModel.getIMACECListObserver().observe(this, serieIndicador -> {
            if (hasValidLatest(serieIndicador)) {
                binding.nScroll.fechaIMACECTextView.setText(viewModel.dateUtcToString(serieIndicador.get(0).getFecha()));
                binding.nScroll.valorIMACECTextView.setText(viewModel.decimalFormat(serieIndicador.get(0).getValor()));
                updateTrend(serieIndicador, binding.nScroll.trendingIMACEC);
            }
            binding.swipeRefresh.setRefreshing(false);
        });

        viewModel.getCobreListObserver().observe(this, serieIndicador -> {
            if (hasValidLatest(serieIndicador)) {
                binding.nScroll.fechaCobreTextView.setText(viewModel.dateUtcToString(serieIndicador.get(0).getFecha()));
                binding.nScroll.valorCobreTextView.setText(viewModel.decimalFormat(serieIndicador.get(0).getValor()));
                updateTrend(serieIndicador, binding.nScroll.trendingCobre);
            }
            binding.swipeRefresh.setRefreshing(false);
        });

        viewModel.getDesempleoListObserver().observe(this, serieIndicador -> {
            if (hasValidLatest(serieIndicador)) {
                binding.nScroll.fechaDesempleoTextView.setText(viewModel.dateUtcToString(serieIndicador.get(0).getFecha()));
                binding.nScroll.valorDesempleoTextView.setText(viewModel.decimalFormat(serieIndicador.get(0).getValor()));
                updateTrend(serieIndicador, binding.nScroll.trendingDesempleo);
            }
            binding.swipeRefresh.setRefreshing(false);
        });

        viewModel.getBitcoinListObserver().observe(this, serieIndicador -> {
            if (hasValidLatest(serieIndicador)) {
                binding.nScroll.fechaBitcoinTextView.setText(viewModel.dateUtcToString(serieIndicador.get(0).getFecha()));
                binding.nScroll.valorBitcoinTextView.setText(viewModel.decimalFormat(serieIndicador.get(0).getValor()));
                updateTrend(serieIndicador, binding.nScroll.trendingBitcoin);
            }
            binding.swipeRefresh.setRefreshing(false);
        });

        viewModel.getIpsaListObserver().observe(this, serieIndicador -> {
            if (hasValidLatest(serieIndicador)) {
                binding.nScroll.fechaIpsaTextView.setText(viewModel.dateUtcToString(serieIndicador.get(0).getFecha()));
                binding.nScroll.valorIpsaTextView.setText(viewModel.decimalFormat(serieIndicador.get(0).getValor()));
                updateTrend(serieIndicador, binding.nScroll.trendingIpsa);
            }
            binding.swipeRefresh.setRefreshing(false);
        });

    }

    private void setUpView() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        CollapsingToolbarLayout coll_toolbar = findViewById(R.id.collapsing_toolbar_layout);
        coll_toolbar.setTitle(getString(R.string.app_name));
        coll_toolbar.setCollapsedTitleTextAppearance(R.style.coll_toolbar_title);
        coll_toolbar.setExpandedTitleTextAppearance(R.style.exp_toolbar_title);
        Objects.requireNonNull(getSupportActionBar()).setDisplayHomeAsUpEnabled(false);

        MobileAds.initialize(this, initializationStatus -> {
        });
        AdView mAdView = findViewById(R.id.adView);
        AdRequest adRequest = new AdRequest.Builder().build();
        mAdView.loadAd(adRequest);

        binding.swipeRefresh.setOnRefreshListener(() -> viewModel.updateValues());
    }

    private boolean hasValidLatest(List<IndicadorList> series) {
        if (series == null || series.isEmpty() || series.get(0) == null) {
            return false;
        }
        IndicadorList latest = series.get(0);
        if (latest.getValor() == null || latest.getFecha() == null) {
            return false;
        }
        try {
            Float.parseFloat(latest.getValor());
            viewModel.dateUtcToString(latest.getFecha());
            return true;
        } catch (RuntimeException error) {
            return false;
        }
    }

    private void updateTrend(List<IndicadorList> series, ImageView trendIcon) {
        int iconRes = R.drawable.ic_trending_up;
        if (series != null && series.size() > 1 && series.get(0) != null && series.get(1) != null
                && series.get(0).getValor() != null && series.get(1).getValor() != null) {
            try {
                if (viewModel.checkValueDecreased(series.get(0).getValor(), series.get(1).getValor())) {
                    iconRes = R.drawable.ic_trending_down;
                }
            } catch (RuntimeException ignored) {
                // Keep the neutral/up icon when the previous observation is malformed.
            }
        }
        trendIcon.setImageResource(iconRes);
    }

    public void goToIndicador(View view) {
        String indicatorKey = (String) view.getTag();
        String cachedData = sharedPreferences.getIndicatorDataByName(indicatorKey);
        if (cachedData == null || cachedData.trim().isEmpty()
                || "null".equals(cachedData.trim()) || "[]".equals(cachedData.trim())) {
            return;
        }
        Intent intent = new Intent(MainActivity.this, IndicadorActivity.class);
        intent.putExtra(DATAYPE, indicatorKey);
        startActivity(intent, ActivityOptions.makeSceneTransitionAnimation(MainActivity.this).toBundle());
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_top, menu);
        return super.onCreateOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_share) {
            shareIndicators();
            return true;
        } else if (item.getItemId() == R.id.showBottomMenu) {
            bottomSheetDialog = new BottomSheetDialog(this, R.style.BottomSheetDialogTheme);
            bottomSheetDialog.setContentView(R.layout.layout_bottom_sheet);
            uiModeOptions();
            View indicadoresSourceCard = bottomSheetDialog.findViewById(R.id.sourceIndicatorsCard);
            if (indicadoresSourceCard != null) {
                indicadoresSourceCard.setOnClickListener(view -> {
                    bottomSheetDialog.dismiss();
                    openExternalUrl(getString(R.string.data_source_indicadores_url));
                });
            }
            View findicSourceCard = bottomSheetDialog.findViewById(R.id.sourceFindicCard);
            if (findicSourceCard != null) {
                findicSourceCard.setOnClickListener(view -> {
                    bottomSheetDialog.dismiss();
                    openExternalUrl(getString(R.string.data_source_findic_url));
                });
            }
            RadioGroup radioGroup = bottomSheetDialog.findViewById(R.id.radio_group);
            if (radioGroup != null) {
                radioGroup.setOnCheckedChangeListener((radioGroup1, checkedId) -> {
                    if (checkedId == R.id.rb_claro) {
                        sharedPreferences.setUIMode(LIGHTMODE);
                        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
                        bottomSheetDialog.dismiss();

                    } else if (checkedId == R.id.rb_oscuro) {
                        sharedPreferences.setUIMode(DARKMODE);
                        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
                        bottomSheetDialog.dismiss();

                    } else if (checkedId == R.id.rb_sistema) {
                        sharedPreferences.setUIMode(PREDETERMINADO);
                        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
                        bottomSheetDialog.dismiss();
                    }
                });
            }
            bottomSheetDialog.show();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void openExternalUrl(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (ActivityNotFoundException ignored) {
            // The source remains visible even if no browser is installed.
        }
    }

    private void uiModeOptions() {
        String modeOptionString = sharedPreferences.getDataByName(MODE_UI);
        RadioButton rb_claro = bottomSheetDialog.findViewById(R.id.rb_claro);
        RadioButton rb_oscuro = bottomSheetDialog.findViewById(R.id.rb_oscuro);
        RadioButton rb_sistema = bottomSheetDialog.findViewById(R.id.rb_sistema);

        if (Build.VERSION.SDK_INT < 29) {
            rb_sistema.setVisibility(View.GONE);
        }

        switch (modeOptionString) {
            case DARKMODE:
                rb_oscuro.setChecked(true);
                break;
            case LIGHTMODE:
                rb_claro.setChecked(true);
                break;
            case PREDETERMINADO:
                rb_sistema.setChecked(true);
        }
    }

    private void shareIndicators() {
        Utils utils = new Utils();
        StringBuilder sb = new StringBuilder();
        sb.append(getString(R.string.share_title)).append("\n\n");

        appendIndicatorSummary(sb, utils.capitalize(getString(R.string.dolar)), binding.nScroll.valorDolarTextView.getText(), binding.nScroll.fechaDolarTextView.getText(), "$");
        appendIndicatorSummary(sb, utils.capitalize(getString(R.string.euro)), binding.nScroll.valorEuroTextView.getText(), binding.nScroll.fechaEuroTextView.getText(), "$");
        appendIndicatorSummary(sb, getString(R.string.uf), binding.nScroll.valorUFTextView.getText(), binding.nScroll.fechaUFTextView.getText(), "$");
        appendIndicatorSummary(sb, getString(R.string.ivp), binding.nScroll.valorIVPTextView.getText(), binding.nScroll.fechaIVPTextView.getText(), "$");
        appendIndicatorSummary(sb, getString(R.string.ipc), binding.nScroll.valorIPCTextView.getText(), binding.nScroll.fechaIPCTextView.getText(), "%");
        appendIndicatorSummary(sb, getString(R.string.utm), binding.nScroll.valorUTMTextView.getText(), binding.nScroll.fechaUTMTextView.getText(), "$");
        appendIndicatorSummary(sb, getString(R.string.imacec), binding.nScroll.valorIMACECTextView.getText(), binding.nScroll.fechaIMACECTextView.getText(), "%");
        appendIndicatorSummary(sb, utils.capitalize(getString(R.string.libra_de_cobre)), binding.nScroll.valorCobreTextView.getText(), binding.nScroll.fechaCobreTextView.getText(), "USD");
        appendIndicatorSummary(sb, utils.capitalize(getString(R.string.desempleo)), binding.nScroll.valorDesempleoTextView.getText(), binding.nScroll.fechaDesempleoTextView.getText(), "%");
        appendIndicatorSummary(sb, getString(R.string.bitcoin), binding.nScroll.valorBitcoinTextView.getText(), binding.nScroll.fechaBitcoinTextView.getText(), "USD");
        appendIndicatorSummary(sb, getString(R.string.ipsa), binding.nScroll.valorIpsaTextView.getText(), binding.nScroll.fechaIpsaTextView.getText(), getString(R.string.points));

        sb.append("\n").append(getString(R.string.share_download_prompt))
                .append("\n").append(getString(R.string.share_playstore_url));

        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, getString(R.string.share_title));
        shareIntent.putExtra(Intent.EXTRA_TEXT, sb.toString());
        startActivity(Intent.createChooser(shareIntent, getString(R.string.share_chooser)));
    }

    private void appendIndicatorSummary(StringBuilder sb, String name, CharSequence valor, CharSequence fecha, String unit) {
        if (valor != null && valor.length() > 0) {
            sb.append("• ").append(name).append(": ");
            if (unit.equals("$")) {
                sb.append("$").append(valor);
            } else if (unit.equals("%")) {
                sb.append(valor).append("%");
            } else {
                sb.append(valor).append(" ").append(unit);
            }
            if (fecha != null && fecha.length() > 0) {
                sb.append(" (").append(fecha).append(")");
            }
            sb.append("\n");
        }
    }

}
