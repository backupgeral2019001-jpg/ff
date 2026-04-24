// ============== Cabeçalho e imports
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.text.*;
import java.awt.*;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;
import java.awt.Desktop;

// ============== Declarações
public class Downloader extends JFrame {

    private JTextArea linksArea;
    private JRadioButton rbAudio128;
    private JRadioButton rbAudioOpus;
    private JRadioButton rbVideo720;
    private JRadioButton rbVideoMAX;
    private JButton btnDownload;
    private JButton btnOpenDownloads;
    private JButton btnUpdateDB;
    private JButton btnLinkGrabber;
    private JLabel logoLabel;
    private JProgressBar progressBar;
    private JLabel progressInfoLabel;

    // ============== Rotina para extração dos arquivos
    private void extrairArquivos() {
        String[] arquivos = {"yt-dlp.exe", "ffmpeg.exe", "cookies.txt"};
        File diretorioAtual = new File(System.getProperty("user.dir"));

        for (String nomeArquivo : arquivos) {
            File destino = new File(diretorioAtual, nomeArquivo);

            if (destino.exists()) {
                System.out.println(nomeArquivo + " já existe, não será extraído novamente.");
                continue;
            }

            try (InputStream in = getClass().getResourceAsStream("/" + nomeArquivo)) {
                if (in == null) {
                    System.err.println("Arquivo não encontrado dentro do JAR: " + nomeArquivo);
                    continue;
                }

                Files.copy(in, destino.toPath(), StandardCopyOption.REPLACE_EXISTING);
                System.out.println("Extraído: " + nomeArquivo);

                if (System.getProperty("os.name").toLowerCase().contains("win")) {
                    try {
                        Files.setAttribute(destino.toPath(), "dos:hidden", true);
                        Files.setAttribute(destino.toPath(), "dos:system", true);
                        System.out.println("Atributos H+S aplicados a: " + nomeArquivo);
                    } catch (IOException e) {
                        System.err.println("Não foi possível aplicar atributos H+S a: " + nomeArquivo);
                    }
                }

            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    // ============== Layout da janela do aplicativo
    public Downloader() {
        extrairArquivos();
        setTitle("Downloader 1.7");
        
        // Ícone da janela (se houver dentro do JAR)
        try (InputStream iconStream = getClass().getResourceAsStream("/icon.png")) {
            if (iconStream != null) {
                setIconImage(javax.imageio.ImageIO.read(iconStream));
            }
        } catch (Exception ex) {
            System.err.println("Ícone não carregado.");
        }
        
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(400, 700);
        setResizable(false);
        setLocationRelativeTo(null);

        JPanel main = new JPanel(new BorderLayout(10, 10));
        main.setBorder(new EmptyBorder(12, 12, 12, 12));
        main.setBackground(Color.BLACK);
        setContentPane(main);

        // ============== Logo
        logoLabel = new JLabel();
        logoLabel.setHorizontalAlignment(SwingConstants.CENTER);
        logoLabel.setOpaque(true);
        logoLabel.setBackground(Color.BLACK);
        try (InputStream in = getClass().getResourceAsStream("/logo.png")) {
            if (in != null) {
                Image img = javax.imageio.ImageIO.read(in);
                Image scaled = img.getScaledInstance(360, 120, Image.SCALE_SMOOTH);
                logoLabel.setIcon(new ImageIcon(scaled));
            } else {
                logoLabel.setText("Downloader");
                logoLabel.setForeground(Color.WHITE);
                logoLabel.setFont(new Font("SansSerif", Font.BOLD, 20));
            }
        } catch (Exception e) {
            logoLabel.setText("Downloader");
            logoLabel.setForeground(Color.WHITE);
            logoLabel.setFont(new Font("SansSerif", Font.BOLD, 20));
        }
        main.add(logoLabel, BorderLayout.NORTH);

        // ============== Campo de links
        JPanel center = new JPanel(new BorderLayout(8, 8));
        center.setBackground(Color.BLACK);

        // --- CONFIGURAÇÃO DE LIMITE DE CARACTERES ---
        final int LIMITE_CARACTERES_POR_LINHA = 43; 

        linksArea = new JTextArea();
        
        ((AbstractDocument) linksArea.getDocument()).setDocumentFilter(new DocumentFilter() {
            @Override
            public void insertString(FilterBypass fb, int offset, String string, AttributeSet attr) throws BadLocationException {
                super.insertString(fb, offset, filtrarTexto(fb, offset, string), attr);
            }

            @Override
            public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs) throws BadLocationException {
                super.replace(fb, offset, length, filtrarTexto(fb, offset, text), attrs);
            }

            private String filtrarTexto(FilterBypass fb, int offset, String text) throws BadLocationException {
                if (text == null || text.isEmpty()) return text;
                Document doc = fb.getDocument();
                Element root = doc.getDefaultRootElement();
                int lineIndex = root.getElementIndex(offset);
                Element lineElement = root.getElement(lineIndex);
                int lineStart = lineElement.getStartOffset();
                int currentLineLengthBefore = offset - lineStart;
                StringBuilder sb = new StringBuilder();
                int currentLineLen = currentLineLengthBefore;
                for (int i = 0; i < text.length(); i++) {
                    char c = text.charAt(i);
                    if (c == '\n' || c == '\r') {
                        sb.append(c);
                        currentLineLen = 0;
                    } else {
                        if (currentLineLen < LIMITE_CARACTERES_POR_LINHA) {
                            sb.append(c);
                            currentLineLen++;
                        }
                    }
                }
                return sb.toString();
            }
        });

        linksArea.setBackground(Color.DARK_GRAY);
        linksArea.setForeground(Color.WHITE);
        linksArea.setCaretColor(Color.WHITE);
        linksArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        linksArea.setLineWrap(false);
        JScrollPane sp = new JScrollPane(linksArea);
        sp.setPreferredSize(new Dimension(380, 100));
        center.add(sp, BorderLayout.CENTER);

        // ============== Botões de seleção (Organizados em 2 colunas)
        JPanel selection = new JPanel(new GridLayout(2, 2, 5, 5));
        selection.setBackground(Color.BLACK);

        rbAudio128 = new JRadioButton("Áudio.mp3-128kbps");
        rbAudioOpus = new JRadioButton("Áudio.opus-maxkbps");
        rbVideo720 = new JRadioButton("Vídeo.mp4-720p");
        rbVideoMAX = new JRadioButton("Vídeo.webm-MAXp");

        for (JRadioButton rb : new JRadioButton[]{rbAudio128, rbAudioOpus, rbVideo720, rbVideoMAX}) {
            rb.setBackground(Color.BLACK);
            rb.setForeground(Color.WHITE);
            rb.setFont(new Font("Arial", Font.PLAIN, 14));
        }

        ButtonGroup bg = new ButtonGroup();
        bg.add(rbAudio128);
        bg.add(rbAudioOpus);
        bg.add(rbVideo720);
        bg.add(rbVideoMAX);
        rbAudio128.setSelected(true);

        selection.add(rbAudio128);
        selection.add(rbVideo720);
        selection.add(rbAudioOpus);
        selection.add(rbVideoMAX);

        center.add(selection, BorderLayout.SOUTH);
        main.add(center, BorderLayout.CENTER);

        // ============== Barra de progresso
        JPanel bottom = new JPanel();
        bottom.setBackground(Color.BLACK);
        bottom.setLayout(new BoxLayout(bottom, BoxLayout.Y_AXIS));

        progressBar = new JProgressBar(0, 100);
        progressBar.setStringPainted(true);
        progressBar.setForeground(new Color(60, 179, 113));
        progressBar.setBackground(Color.DARK_GRAY);
        progressBar.setPreferredSize(new Dimension(480, 22));

        progressInfoLabel = new JLabel("Aguardando...");
        progressInfoLabel.setForeground(Color.WHITE);
        progressInfoLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        bottom.add(progressBar);
        bottom.add(Box.createVerticalStrut(8));
        bottom.add(progressInfoLabel);
        bottom.add(Box.createVerticalStrut(10));

        // ============== Botão de download
        btnDownload = new JButton("Baixar");
        btnDownload.setBackground(Color.GRAY);
        btnDownload.setForeground(Color.WHITE);
        btnDownload.setFocusPainted(false);
        btnDownload.setFont(new Font("Arial", Font.BOLD, 40));
        btnDownload.setAlignmentX(Component.CENTER_ALIGNMENT);
        configurarAcaoDownload();
        bottom.add(btnDownload);
        bottom.add(Box.createVerticalStrut(8));

        // ============== Botão abrir pasta
        btnOpenDownloads = new JButton("DOWNLOADS");
        btnOpenDownloads.setBackground(new Color(255, 215, 0)); // Amarelo/Dourado estilo pastas Windows
        btnOpenDownloads.setForeground(Color.BLACK); // Texto preto para melhor contraste no amarelo
        btnOpenDownloads.setFocusPainted(false);
        btnOpenDownloads.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnOpenDownloads.setMaximumSize(new Dimension(380, 40));
        btnOpenDownloads.addActionListener(e -> {
            try {
                Path downloadsPath = Paths.get(System.getProperty("user.dir")).resolve("Downloads");
                if (!Files.exists(downloadsPath)) Files.createDirectories(downloadsPath);
                Desktop.getDesktop().open(downloadsPath.toFile());
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Erro ao abrir pasta: " + ex.getMessage());
            }
        });
        bottom.add(btnOpenDownloads);
        bottom.add(Box.createVerticalStrut(8));

        // ============== Botão Atualizar Banco de Dados
        btnUpdateDB = new JButton("Atualizar Banco de Dados");
        btnUpdateDB.setBackground(Color.GRAY);
        btnUpdateDB.setForeground(Color.WHITE);
        btnUpdateDB.setFocusPainted(false);
        btnUpdateDB.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnUpdateDB.setMaximumSize(new Dimension(380, 40));
        btnUpdateDB.addActionListener(e -> updateDatabase());
        bottom.add(btnUpdateDB);
        bottom.add(Box.createVerticalStrut(8));

        // ============== Botão Link Grabber
        btnLinkGrabber = new JButton("Link Grabber p/ navegador");
        btnLinkGrabber.setBackground(Color.GRAY);
        btnLinkGrabber.setForeground(Color.WHITE);
        btnLinkGrabber.setFocusPainted(false);
        btnLinkGrabber.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnLinkGrabber.setMaximumSize(new Dimension(380, 40));
        btnLinkGrabber.addActionListener(e -> openLinkGrabber());
        bottom.add(btnLinkGrabber);

        bottom.add(Box.createVerticalStrut(4));
        main.add(bottom, BorderLayout.SOUTH);
    }

    // ============== AÇÃO DO BOTÃO "BAIXAR"
    private void configurarAcaoDownload() {
        btnDownload.addActionListener(e -> {
            new Thread(() -> {
                try {
                    Path downloadsPath = Paths.get(System.getProperty("user.dir")).resolve("Downloads");
                    if (!Files.exists(downloadsPath)) Files.createDirectories(downloadsPath);
                    String[] links = linksArea.getText().split("\\r?\\n");
                    int totalLinks = links.length;
                    for (int i = 0; i < totalLinks; i++) {
                        String link = links[i].trim();
                        if (link.isEmpty()) continue;
                        String cmd = null;
                        if (rbAudio128.isSelected()) {
                            cmd = "yt-dlp --cookies cookies.txt -x --audio-format mp3 --audio-quality 5 --embed-thumbnail --add-metadata --metadata-from-title \"%(title)s\" --output \"" + downloadsPath + "\\MP3 %(uploader)s - %(title)s [%(id)s].%(ext)s\" \"" + link + "\"";
                        } else if (rbAudioOpus.isSelected()) {
                            cmd = "yt-dlp --cookies cookies.txt -x --audio-quality 0 --embed-thumbnail --add-metadata --metadata-from-title \"%(title)s\" --output \"" + downloadsPath + "\\Opus %(uploader)s - %(title)s [%(id)s].%(ext)s\" \"" + link + "\"";
                        } else if (rbVideo720.isSelected()) {
                            cmd = "yt-dlp --cookies cookies.txt -f \"bestvideo[height<=720][ext=webm]+bestaudio[ext=webm]/bestvideo[height<=720][ext=mp4]+bestaudio[ext=m4a]\" -o \"" + downloadsPath + "\\720 %(uploader)s - %(title)s [%(id)s].%(ext)s\" \"" + link + "\"";
                        } else if (rbVideoMAX.isSelected()) {
                            cmd = "yt-dlp --cookies cookies.txt -o \"" + downloadsPath + "\\TOP %(uploader)s - %(title)s [%(id)s].%(ext)s\" \"" + link + "\"";
                        }
                        final int currentIdx = i;
                        final String currentLink = link;
                        SwingUtilities.invokeLater(() -> progressInfoLabel.setText("Baixando " + (currentIdx + 1) + "/" + totalLinks));
                        ProcessBuilder pb = new ProcessBuilder("cmd.exe", "/c", cmd);
                        pb.redirectErrorStream(true);
                        Process process = pb.start();
                        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                            while (reader.readLine() != null) { }
                        }
                        process.waitFor();
                        int progress = (int) (((i + 1) / (double) totalLinks) * 100);
                        SwingUtilities.invokeLater(() -> progressBar.setValue(progress));
                    }
                    SwingUtilities.invokeLater(() -> {
                        progressInfoLabel.setText("Download concluído!");
                        progressBar.setValue(100);
                        Toolkit.getDefaultToolkit().beep();
                        JOptionPane.showMessageDialog(this, "✅ Todos os downloads foram concluídos com sucesso!", "Downloads finalizados!", JOptionPane.INFORMATION_MESSAGE);
                    });
                } catch (Exception ex) {
                    SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this, "Erro: " + ex.getMessage(), "Erro", JOptionPane.ERROR_MESSAGE));
                }
            }).start();
        });
    }

    // ============== AÇÃO DO BOTÃO "ATUALIZAR"
    private void updateDatabase() {
        new Thread(() -> {
            SwingUtilities.invokeLater(() -> {
                btnUpdateDB.setEnabled(false);
                progressInfoLabel.setText("Conectando ao GitHub...");
                progressBar.setIndeterminate(true);
            });

            try {
                Path ytPath = Paths.get(System.getProperty("user.dir")).resolve("yt-dlp.exe");
                
                // 1. Remove atributos de proteção no Windows para permitir a substituição
                if (System.getProperty("os.name").toLowerCase().contains("win") && Files.exists(ytPath)) {
                    try {
                        ProcessBuilder pbAttrib = new ProcessBuilder("attrib", "-H", "-S", ytPath.toString());
                        pbAttrib.start().waitFor();
                    } catch (Exception ignored) {}
                }

                // 2. Realiza o download direto do GitHub
                URL url = new URL("https://github.com/yt-dlp/yt-dlp/releases/latest/download/yt-dlp.exe");
                HttpURLConnection httpConn = (HttpURLConnection) url.openConnection();
                httpConn.setRequestProperty("User-Agent", "Mozilla/5.0");
                
                int responseCode = httpConn.getResponseCode();
                if (responseCode == HttpURLConnection.HTTP_OK) {
                    try (InputStream inputStream = httpConn.getInputStream();
                         FileOutputStream outputStream = new FileOutputStream(ytPath.toFile())) {
                        
                        byte[] buffer = new byte[4096];
                        int bytesRead;
                        while ((bytesRead = inputStream.read(buffer)) != -1) {
                            outputStream.write(buffer, 0, bytesRead);
                        }
                    }
                } else {
                    throw new IOException("Falha ao conectar ao GitHub. Código: " + responseCode);
                }

                // 3. Reaplica os atributos H+S no Windows
                if (System.getProperty("os.name").toLowerCase().contains("win") && Files.exists(ytPath)) {
                    try {
                        Files.setAttribute(ytPath, "dos:hidden", true);
                        Files.setAttribute(ytPath, "dos:system", true);
                    } catch (IOException ignored) {}
                }

                SwingUtilities.invokeLater(() -> {
                    progressBar.setIndeterminate(false);
                    progressBar.setValue(100);
                    progressInfoLabel.setText("yt-dlp atualizado com sucesso!");
                    JOptionPane.showMessageDialog(this, "✅ yt-dlp.exe atualizado diretamente do GitHub!", "Atualização Concluída", JOptionPane.INFORMATION_MESSAGE);
                    btnUpdateDB.setEnabled(true);
                });

            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    progressBar.setIndeterminate(false);
                    progressInfoLabel.setText("Erro na atualização.");
                    JOptionPane.showMessageDialog(this, "Erro ao baixar do GitHub: " + ex.getMessage(), "Erro", JOptionPane.ERROR_MESSAGE);
                    btnUpdateDB.setEnabled(true);
                });
            }
        }).start();
    }

    // ============== AÇÃO DO BOTÃO "LINK GRABBER"
    private void openLinkGrabber() {
        try {
            Desktop.getDesktop().browse(new URI("https://chromewebstore.google.com/detail/link-grabber/caodelkhipncidmoebgbbeemedohcdma"));
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Erro ao abrir o navegador: " + ex.getMessage(), "Erro", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ============== Inicializador do aplicativo
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Downloader().setVisible(true));
    }
}
