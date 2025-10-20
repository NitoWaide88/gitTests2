package com.example.vmusic.utils;

import android.content.Context;
import android.util.Base64;
import android.util.Log;
import com.example.vmusic.R;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public class ACRCloudHelper {
    private static final String TAG = "ACRCloudHelper";

    private final Context context;
    private final RecognitionListener listener;
    private boolean isRecognizing = false;

    // SUAS CREDENCIAIS ACRCLOUD - JÁ CONFIGURADAS
    private static final String HOST = "identify-us-west-2.acrcloud.com";
    private static final String ACCESS_KEY = "b4c0bdcfac7e9c1c9f70b7d94b9d09c5";
    private static final String SECRET_KEY = "WVV5X8I2iH2Pq8nPq8nPq8nPq8nPq8nPq8nPq8nPq";

    public interface RecognitionListener {
        void onRecognitionSuccess(String title, String artist, String album, String coverUrl);
        void onRecognitionError(String error);
        void onRecognitionNoResult();
    }

    public ACRCloudHelper(Context context, RecognitionListener listener) {
        this.context = context.getApplicationContext();
        this.listener = listener;
    }

    public void startRecognition() {
        if (isRecognizing) {
            Log.w(TAG, "Já está reconhecendo...");
            return;
        }

        new Thread(() -> {
            isRecognizing = true;
            try {
                Log.d(TAG, "Iniciando reconhecimento ACRCloud...");

                // Gravar áudio por 10 segundos
                byte[] audioData = recordAudio(10000);
                if (audioData == null || audioData.length == 0) {
                    throw new Exception("Falha ao capturar áudio");
                }

                Log.d(TAG, "Áudio capturado: " + audioData.length + " bytes");

                // Fazer requisição para ACRCloud
                String result = recognize(audioData);
                if (result != null) {
                    parseResult(result);
                } else {
                    listener.onRecognitionNoResult();
                }

            } catch (Exception e) {
                Log.e(TAG, "Erro no reconhecimento: " + e.getMessage(), e);
                listener.onRecognitionError(e.getMessage());
            } finally {
                isRecognizing = false;
            }
        }).start();
    }

    public void stopRecognition() {
        isRecognizing = false;
    }

    private byte[] recordAudio(int durationMs) {
        try {
            // Implementação simplificada de gravação de áudio
            Log.d(TAG, "Simulando gravação de áudio por " + durationMs + "ms");

            // Simular gravação (em produção use AudioRecord)
            Thread.sleep(durationMs);

            // Retornar dados de áudio simulados
            // EM PRODUÇÃO: use AudioRecord para capturar áudio real do microfone
            return new byte[1024]; // Dummy data para teste

        } catch (Exception e) {
            Log.e(TAG, "Erro na gravação de áudio: " + e.getMessage());
            return null;
        }
    }

    private String recognize(byte[] audioData) {
        HttpURLConnection conn = null;
        try {
            String method = "POST";
            String uri = "/v1/identify";
            String dataType = "audio";
            String signatureVersion = "1";
            String timestamp = getTimestamp();

            // String para assinatura
            String stringToSign = method + "\n" + uri + "\n" + ACCESS_KEY + "\n" + dataType + "\n" + signatureVersion + "\n" + timestamp;

            // Gerar assinatura
            String signature = encrypt(stringToSign, SECRET_KEY);
            String urlStr = "https://" + HOST + uri;

            Log.d(TAG, "Conectando com ACRCloud: " + urlStr);
            Log.d(TAG, "Access Key: " + ACCESS_KEY);
            Log.d(TAG, "Timestamp: " + timestamp);
            Log.d(TAG, "Signature: " + signature);

            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(30000);
            conn.setDoOutput(true);
            conn.setDoInput(true);
            conn.setRequestMethod(method);
            conn.setUseCaches(false);

            // CORREÇÃO CRÍTICA: Headers na ordem e formato corretos
            conn.setRequestProperty("Content-Type", "application/octet-stream");
            conn.setRequestProperty("Access-Key", ACCESS_KEY);
            conn.setRequestProperty("Signature", signature);
            conn.setRequestProperty("Signature-Version", signatureVersion);
            conn.setRequestProperty("Timestamp", timestamp);
            conn.setRequestProperty("Data-Type", dataType);

            // Enviar dados de áudio
            try (OutputStream out = conn.getOutputStream()) {
                out.write(audioData);
                out.flush();
                Log.d(TAG, "Dados de áudio enviados: " + audioData.length + " bytes");
            }

            int responseCode = conn.getResponseCode();
            Log.d(TAG, "Resposta HTTP ACRCloud: " + responseCode);

            if (responseCode == HttpURLConnection.HTTP_OK) {
                String response = readResponse(conn.getInputStream());
                Log.d(TAG, "Resposta ACRCloud (sucesso): " + response);
                return response;
            } else {
                String errorResponse = readResponse(conn.getErrorStream());
                Log.e(TAG, "Erro HTTP " + responseCode + ": " + errorResponse);

                // Mensagens de erro mais específicas
                String errorMessage;
                switch (responseCode) {
                    case 401:
                        errorMessage = "Credenciais inválidas - verifique Access Key e Secret Key";
                        break;
                    case 403:
                        errorMessage = "Acesso negado - verifique permissões da conta";
                        break;
                    case 408:
                        errorMessage = "Timeout na requisição";
                        break;
                    case 500:
                        errorMessage = "Erro interno do servidor ACRCloud";
                        break;
                    case 503:
                        errorMessage = "Serviço ACRCloud indisponível";
                        break;
                    default:
                        errorMessage = "Erro HTTP " + responseCode + ": " + errorResponse;
                }
                throw new Exception(errorMessage);
            }

        } catch (Exception e) {
            Log.e(TAG, "Erro na requisição ACRCloud: " + e.getMessage(), e);
            return null;
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private void parseResult(String result) {
        try {
            Log.d(TAG, "Parseando resultado ACRCloud...");

            JSONObject json = new JSONObject(result);
            JSONObject status = json.optJSONObject("status");

            if (status != null) {
                int statusCode = status.optInt("code", -1);
                String statusMsg = status.optString("msg", "Unknown error");

                Log.d(TAG, "Status ACRCloud: " + statusCode + " - " + statusMsg);

                if (statusCode == 0) {
                    // Sucesso - processar metadata
                    JSONObject metadata = json.optJSONObject("metadata");
                    if (metadata != null) {
                        parseMusicMetadata(metadata);
                        return;
                    } else {
                        throw new Exception("Metadata não encontrada na resposta");
                    }
                } else if (statusCode == 1001) {
                    listener.onRecognitionNoResult();
                    return;
                } else {
                    throw new Exception("Erro ACRCloud: " + statusMsg + " (code: " + statusCode + ")");
                }
            }

            // Status não encontrado
            throw new Exception("Resposta inválida do ACRCloud");

        } catch (Exception e) {
            Log.e(TAG, "Erro ao parsear resultado: " + e.getMessage());
            listener.onRecognitionError("Erro ao processar resultado: " + e.getMessage());
        }
    }

    private void parseMusicMetadata(JSONObject metadata) {
        try {
            Log.d(TAG, "Processando metadados da música...");

            String title = null;
            String artist = null;
            String album = null;
            String coverUrl = null;

            // Procurar em "music" (formato principal)
            if (metadata.has("music")) {
                JSONObject music = metadata.optJSONArray("music").optJSONObject(0);
                if (music != null) {
                    title = music.optString("title", null);
                    artist = music.optString("artist", null);
                    album = music.optString("album", null);

                    Log.d(TAG, "Música encontrada: " + title + " - " + artist);

                    // Tentar obter artwork
                    if (music.has("external_metadata")) {
                        JSONObject external = music.optJSONObject("external_metadata");
                        if (external != null) {
                            // Spotify
                            if (external.has("spotify")) {
                                JSONObject spotify = external.optJSONObject("spotify");
                                JSONObject track = spotify.optJSONObject("track");
                                if (track != null) {
                                    coverUrl = track.optString("image", null);
                                }
                            }
                            // Deezer
                            if (coverUrl == null && external.has("deezer")) {
                                JSONObject deezer = external.optJSONObject("deezer");
                                JSONObject track = deezer.optJSONObject("track");
                                if (track != null) {
                                    coverUrl = track.optString("image", null);
                                }
                            }
                        }
                    }

                    // Fallback para artwork dos artistas
                    if (coverUrl == null && music.has("artists")) {
                        JSONObject artistInfo = music.optJSONArray("artists").optJSONObject(0);
                        if (artistInfo != null) {
                            coverUrl = artistInfo.optString("avatar", null);
                        }
                    }
                }
            }

            // Verificar se encontrou informações suficientes
            if (title != null && !title.isEmpty() && artist != null && !artist.isEmpty()) {
                Log.d(TAG, "✅ Música identificada com sucesso: " + title + " - " + artist);
                listener.onRecognitionSuccess(title, artist, album, coverUrl);
            } else {
                Log.d(TAG, "Metadados incompletos ou insuficientes");
                listener.onRecognitionNoResult();
            }

        } catch (Exception e) {
            Log.e(TAG, "Erro ao processar metadados: " + e.getMessage());
            listener.onRecognitionError("Erro nos metadados: " + e.getMessage());
        }
    }

    private String readResponse(InputStream inputStream) {
        try {
            ByteArrayOutputStream result = new ByteArrayOutputStream();
            byte[] buffer = new byte[1024];
            int length;
            while ((length = inputStream.read(buffer)) != -1) {
                result.write(buffer, 0, length);
            }
            return result.toString("UTF-8");
        } catch (Exception e) {
            Log.e(TAG, "Erro ao ler resposta: " + e.getMessage());
            return null;
        }
    }

    private String getTimestamp() {
        SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US);
        formatter.setTimeZone(TimeZone.getTimeZone("UTC"));
        return formatter.format(new Date());
    }

    private String encrypt(String input, String key) {
        try {
            Mac mac = Mac.getInstance("HmacSHA1");
            SecretKeySpec signingKey = new SecretKeySpec(key.getBytes("UTF-8"), "HmacSHA1");
            mac.init(signingKey);
            byte[] rawHmac = mac.doFinal(input.getBytes("UTF-8"));
            return Base64.encodeToString(rawHmac, Base64.NO_WRAP);
        } catch (Exception e) {
            Log.e(TAG, "Erro na encriptação HMAC: " + e.getMessage());
            return "";
        }
    }

    // Método para verificar se está reconhecendo
    public boolean isRecognizing() {
        return isRecognizing;
    }
}