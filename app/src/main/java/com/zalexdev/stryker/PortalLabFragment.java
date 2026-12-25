package com.zalexdev.stryker;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import java.io.BufferedReader;
import java.io.InputStreamReader;

public class PortalLabFragment extends Fragment {
    private static final String LOG_PATH = "/data/local/tmp/captiv_oss/live.log";
    private static final String SCRIPT_PATH = "/data/local/tmp/captiv_oss/portal_lab.py";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        LinearLayout root = new LinearLayout(requireContext());
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        root.setPadding(pad, pad, pad, pad);

        EditText ifaceInput = new EditText(requireContext());
        ifaceInput.setHint("Interface (e.g. wlan1)");
        EditText ssidInput = new EditText(requireContext());
        ssidInput.setHint("SSID");
        EditText chInput = new EditText(requireContext());
        chInput.setHint("Channel (e.g. 6)");

        Button startBtn = new Button(requireContext());
        startBtn.setText("Start Portal Lab");
        Button stopBtn = new Button(requireContext());
        stopBtn.setText("Stop");
        Button logsBtn = new Button(requireContext());
        logsBtn.setText("Refresh Logs");

        TextView logsView = new TextView(requireContext());
        logsView.setTextIsSelectable(true);
        ScrollView scroll = new ScrollView(requireContext());
        scroll.addView(logsView);

        root.addView(ifaceInput);
        root.addView(ssidInput);
        root.addView(chInput);
        root.addView(startBtn);
        root.addView(stopBtn);
        root.addView(logsBtn);
        root.addView(scroll);

        startBtn.setOnClickListener(v -> {
            String iface = safe(ifaceInput.getText().toString(), "wlan1");
            String ssid = safe(ssidInput.getText().toString(), "LabAP");
            String ch = safe(chInput.getText().toString(), "6");
            String cmd = "mkdir -p /data/local/tmp/captiv_oss && : > " + LOG_PATH
                    + " && nohup python3 " + SCRIPT_PATH
                    + " --non-interactive --iface '" + iface + "' --ssid '" + ssid + "' --channel '" + ch + "'"
                    + " >> " + LOG_PATH + " 2>&1 & echo STARTED";
            runRootAsync(cmd, logsView);
        });

        stopBtn.setOnClickListener(v -> runRootAsync(
                "pkill -f portal_lab.py 2>/dev/null || true; echo STOPPED", logsView));

        logsBtn.setOnClickListener(v -> runRootAsync(
                "tail -n 80 " + LOG_PATH + " 2>/dev/null || echo 'No logs yet'", logsView));

        return root;
    }

    private static String safe(String s, String fallback) {
        String t = s == null ? "" : s.trim().replace("'", "");
        return t.isEmpty() ? fallback : t;
    }

    private void runRootAsync(String cmd, TextView target) {
        new Thread(() -> {
            String out;
            try {
                Process p = new ProcessBuilder("su", "-c", cmd).redirectErrorStream(true).start();
                BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) sb.append(line).append('\n');
                p.waitFor();
                out = sb.toString().trim();
            } catch (Exception e) {
                out = "Error: " + e.getMessage();
            }
            String finalOut = out;
            if (isAdded()) requireActivity().runOnUiThread(() -> target.setText(finalOut));
        }).start();
    }
}
