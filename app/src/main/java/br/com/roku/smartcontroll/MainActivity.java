package br.com.roku.smartcontroll;

import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import br.com.roku.smartcontroll.network.RokuEcpClient;

public class MainActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "roku_prefs";
    private static final String KEY_TV_ATIVA = "tv_ativa";
    private static final String KEY_IP_GI = "ip_tv_gi";
    private static final String KEY_IP_JOSS = "ip_the_joss";
    private static final String DEFAULT_IP_GI = "192.168.1.7";

    private static final String NOME_GI = "GI Tv";
    private static final String NOME_JOSS = "Tássio Tv";

    private SharedPreferences prefs;
    private RokuEcpClient rokuClient;
    private String tvAtiva = NOME_GI;

    private TextView txtTvAtiva;
    private EditText editIp;
    private TextView txtStatus;
    private Button btnTvGi;
    private Button btnTvJoss;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        tvAtiva = prefs.getString(KEY_TV_ATIVA, NOME_GI);

        String ipInicial = getIpPorTv(tvAtiva);
        rokuClient = new RokuEcpClient(ipInicial);

        txtTvAtiva = findViewById(R.id.txtTvAtiva);
        editIp = findViewById(R.id.editIp);
        txtStatus = findViewById(R.id.txtStatus);
        btnTvGi = findViewById(R.id.btnTvGi);
        btnTvJoss = findViewById(R.id.btnTvJoss);

        selecionarTv(tvAtiva, false);

        btnTvGi.setOnClickListener(v -> selecionarTv(NOME_GI, true));
        btnTvJoss.setOnClickListener(v -> selecionarTv(NOME_JOSS, true));

        Button btnSalvarIp = findViewById(R.id.btnSalvarIp);
        btnSalvarIp.setOnClickListener(v -> {
            String novoIp = editIp.getText().toString().trim();
            if (!novoIp.isEmpty()) {
                salvarIpPorTv(tvAtiva, novoIp);
                rokuClient.setIpRoku(novoIp);
                atualizarCabecalho(novoIp);
                setStatus("Salvo em " + tvAtiva + ": " + novoIp);
            } else {
                setStatus("Informe um IP válido para " + tvAtiva + ".");
            }
        });

        bindKey(R.id.btnPular, "Select", "Pular Anúncio");
        bindKey(R.id.btnMutar, "VolumeMute", "Mutar/Desmutar");
        bindKey(R.id.btnVolMais, "VolumeUp", "Volume +");
        bindKey(R.id.btnVolMenos, "VolumeDown", "Volume -");
        bindKey(R.id.btnCima, "Up", "Cima");
        bindKey(R.id.btnBaixo, "Down", "Baixo");
        bindKey(R.id.btnEsquerda, "Left", "Esquerda");
        bindKey(R.id.btnDireita, "Right", "Direita");
        bindKey(R.id.btnOk, "Select", "OK");
        bindKey(R.id.btnVoltar, "Back", "Voltar");

        Button btnStatus = findViewById(R.id.btnStatus);
        btnStatus.setOnClickListener(v -> {
            String ipAtual = rokuClient.getIpRoku();
            if (ipAtual == null || ipAtual.isEmpty()) {
                setStatus("Cadastre o IP da " + tvAtiva + " antes de consultar.");
                return;
            }
            setStatus("Consultando " + tvAtiva + " (" + ipAtual + ")...");
            rokuClient.queryGet("/query/media-player", new RokuEcpClient.Callback<String>() {
                @Override
                public void onSuccess(String xml) {
                    runOnUiThread(() -> setStatus("[" + tvAtiva + "]\n" + xml));
                }

                @Override
                public void onError(String message) {
                    runOnUiThread(() -> setStatus("[" + tvAtiva + "] " + message));
                }
            });
        });
    }

    private void selecionarTv(String nomeTv, boolean exibirMensagem) {
        this.tvAtiva = nomeTv;
        prefs.edit().putString(KEY_TV_ATIVA, nomeTv).apply();

        String ip = getIpPorTv(nomeTv);
        rokuClient.setIpRoku(ip);
        editIp.setText(ip);
        atualizarCabecalho(ip);

        if (NOME_GI.equals(nomeTv)) {
            btnTvGi.setTextColor(Color.parseColor("#4ADE80"));
            btnTvJoss.setTextColor(Color.parseColor("#94A3B8"));
        } else {
            btnTvJoss.setTextColor(Color.parseColor("#4ADE80"));
            btnTvGi.setTextColor(Color.parseColor("#94A3B8"));
        }

        if (exibirMensagem) {
            if (ip.isEmpty()) {
                setStatus(nomeTv + " selecionada — digite o IP dela e toque em Salvar.");
            } else {
                setStatus("Ativo: " + nomeTv + " (" + ip + ")");
            }
        }
    }

    private void atualizarCabecalho(String ip) {
        String sufixoIp = (ip == null || ip.isEmpty()) ? "sem IP" : ip;
        txtTvAtiva.setText(tvAtiva + " • " + sufixoIp);
    }

    private String getIpPorTv(String nomeTv) {
        if (NOME_JOSS.equals(nomeTv)) {
            return prefs.getString(KEY_IP_JOSS, "");
        }
        return prefs.getString(KEY_IP_GI, DEFAULT_IP_GI);
    }

    private void salvarIpPorTv(String nomeTv, String ip) {
        String chave = NOME_JOSS.equals(nomeTv) ? KEY_IP_JOSS : KEY_IP_GI;
        prefs.edit().putString(chave, ip).apply();
    }

    private void bindKey(int buttonId, String rokuKey, String label) {
        Button button = findViewById(buttonId);
        button.setOnClickListener(v -> {
            String ipAtual = rokuClient.getIpRoku();
            if (ipAtual == null || ipAtual.isEmpty()) {
                setStatus("Cadastre o IP da " + tvAtiva + " primeiro.");
                return;
            }
            rokuClient.sendKeypress(rokuKey, new RokuEcpClient.Callback<Integer>() {
                @Override
                public void onSuccess(Integer code) {
                    runOnUiThread(() -> setStatus("[" + tvAtiva + "] " + label + " -> HTTP " + code));
                }

                @Override
                public void onError(String message) {
                    runOnUiThread(() -> setStatus("[" + tvAtiva + "] " + message));
                }
            });
        });
    }

    private void setStatus(String text) {
        txtStatus.setText(text);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (rokuClient != null) {
            rokuClient.shutdown();
        }
    }
}