package cl.nelsonmc.indicadores.presentation.indicadores;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.widget.TextView;

import com.github.mikephil.charting.components.MarkerView;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.highlight.Highlight;
import com.github.mikephil.charting.utils.MPPointF;

import java.util.List;

import cl.nelsonmc.indicadores.R;
import cl.nelsonmc.indicadores.common.Utils;

public class CustomMarkerView extends MarkerView {

    private final TextView tvValor;
    private final List<String> fechasList;
    private final Utils utils;
    private final Paint selectedPointFillPaint;
    private final Paint selectedPointStrokePaint;
    private final float selectedPointRadius;

    public CustomMarkerView(Context context, List<String> fechasList) {
        super(context, R.layout.marker_view);
        this.fechasList = fechasList;
        this.utils = new Utils();
        tvValor = findViewById(R.id.tvMarkerValor);

        float density = context.getResources().getDisplayMetrics().density;
        selectedPointRadius = 4f * density;

        selectedPointFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        selectedPointFillPaint.setColor(Color.BLUE);
        selectedPointFillPaint.setStyle(Paint.Style.FILL);

        selectedPointStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        selectedPointStrokePaint.setColor(Color.WHITE);
        selectedPointStrokePaint.setStyle(Paint.Style.STROKE);
        selectedPointStrokePaint.setStrokeWidth(1.5f * density);
    }

    @Override
    public void refreshContent(Entry e, Highlight highlight) {
        int index = (int) e.getX();
        String fecha = (index >= 0 && index < fechasList.size()) ? fechasList.get(index) : "";
        tvValor.setText(fecha + ": " + utils.decimalFormat(e.getY()));
        super.refreshContent(e, highlight);
    }

    @Override
    public MPPointF getOffset() {
        return new MPPointF(-(getWidth() / 2f), -getHeight());
    }

    @Override
    public MPPointF getOffsetForDrawingAtPoint(float posX, float posY) {
        MPPointF offset = super.getOffsetForDrawingAtPoint(posX, posY);
        if (getChartView() == null) {
            return offset;
        }

        float margin = 8f * getContext().getResources().getDisplayMetrics().density;
        float chartWidth = getChartView().getWidth();
        if (posX + offset.x < margin) {
            offset.x = margin - posX;
        } else if (posX + offset.x + getWidth() > chartWidth - margin) {
            offset.x = chartWidth - margin - posX - getWidth();
        }
        return offset;
    }

    @Override
    public void draw(Canvas canvas, float posX, float posY) {
        canvas.drawCircle(posX, posY, selectedPointRadius, selectedPointFillPaint);
        canvas.drawCircle(posX, posY, selectedPointRadius, selectedPointStrokePaint);
        super.draw(canvas, posX, posY);
    }
}
