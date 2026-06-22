package com.vanimo.germanylivewallpaper;

import android.app.Activity;
import android.app.WallpaperManager;
import android.content.ComponentName;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;

public class MainActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Button btn = findViewById(R.id.setBtn);
        btn.setOnClickListener(v -> openWallpaperPreview());
    }

    private void openWallpaperPreview() {
        try {
            Intent intent = new Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER);
            intent.putExtra(
                    WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                    new ComponentName(this, GermanyWallpaperService.class));
            startActivity(intent);
        } catch (Exception e1) {
            try {
                startActivity(new Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER));
            } catch (Exception e2) {
                Toast.makeText(this,
                        "Open Settings > Wallpaper > Live wallpapers and pick Deutschland 2026",
                        Toast.LENGTH_LONG).show();
            }
        }
    }
}
