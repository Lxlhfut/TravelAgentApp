package com.example.travelagent;

import android.graphics.Color;
import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.amap.api.maps.AMap;
import com.amap.api.maps.MapView;
import com.amap.api.maps.model.BitmapDescriptorFactory;
import com.amap.api.maps.model.LatLng;
import com.amap.api.maps.model.MarkerOptions;
import com.amap.api.maps.model.PolylineOptions;
import java.util.ArrayList;
import java.util.List;

public class MapActivity extends AppCompatActivity {

    private MapView mapView;
    private AMap aMap;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_map);

        mapView = findViewById(R.id.map_view);
        ImageButton btnBack = findViewById(R.id.btn_back);
        btnBack.setOnClickListener(v -> finish());

        try {
            mapView.onCreate(savedInstanceState);
            aMap = mapView.getMap();
        } catch (Exception e) {
            Toast.makeText(this, "地图初始化失败，请检查高德Key配置", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        // 获取传递的坐标
        double[] lats = getIntent().getDoubleArrayExtra("lats");
        double[] lngs = getIntent().getDoubleArrayExtra("lngs");
        String[] titles = getIntent().getStringArrayExtra("titles");

        if (lats == null || lngs == null || lats.length == 0 || lats.length != lngs.length) {
            Toast.makeText(this, "没有可显示的地图坐标", Toast.LENGTH_SHORT).show();
            // 不 finish，用户仍可看到空白地图
            return;
        }

        List<LatLng> points = new ArrayList<>();
        for (int i = 0; i < lats.length; i++) {
            LatLng latLng = new LatLng(lats[i], lngs[i]);
            points.add(latLng);
            aMap.addMarker(new MarkerOptions()
                    .position(latLng)
                    .title(titles != null && i < titles.length ? titles[i] : "")
                    .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)));
        }
        // 绘制连线
        if (points.size() > 1) {
            aMap.addPolyline(new PolylineOptions()
                    .addAll(points)
                    .width(8)
                    .color(Color.BLUE));
        }
        // 移动摄像头到第一个点
        if (!points.isEmpty()) {
            aMap.moveCamera(com.amap.api.maps.CameraUpdateFactory.newLatLngZoom(points.get(0), 12));
        }
    }

    @Override protected void onResume() { super.onResume(); mapView.onResume(); }
    @Override protected void onPause() { super.onPause(); mapView.onPause(); }
    @Override protected void onDestroy() { super.onDestroy(); mapView.onDestroy(); }
    @Override protected void onSaveInstanceState(Bundle outState) { super.onSaveInstanceState(outState); mapView.onSaveInstanceState(outState); }
}