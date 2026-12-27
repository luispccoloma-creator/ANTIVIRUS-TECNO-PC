package com.tecnopc.antivirus;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.View;

class Anillo extends View {
    private final Paint pincel = new Paint(Paint.ANTI_ALIAS_FLAG);

    Anillo(Context c) {
        super(c);
        pincel.setStyle(Paint.Style.STROKE);
        pincel.setStrokeCap(Paint.Cap.ROUND);
        pincel.setStrokeWidth(8 * getResources().getDisplayMetrics().density);
        pincel.setColor(Color.rgb(0, 229, 255));
    }

    @Override
    protected void onDraw(Canvas lienzo) {
        float borde = pincel.getStrokeWidth() / 2;
        float giro = (SystemClock.uptimeMillis() % 1200) * 0.3f;
        lienzo.drawArc(borde, borde, getWidth() - borde, getHeight() - borde,
                giro, 100, false, pincel);
        postInvalidateOnAnimation();
    }
}
