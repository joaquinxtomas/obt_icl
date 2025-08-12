package org.ml;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;



public class Main extends Application {
    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) throws Exception {
        //configuración del webdriver
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--headless");
        options.addArguments("--disable-gpu");
        WebDriver driver = new ChromeDriver(options);
        driver.get("https://biblioteca.afip.gob.ar/cuadroslegislativos/cuadroLegislativo.aspx?i=5");

        //labels con sus inputs
        Label labelLit = new Label("Cantidad de Litros");
        TextField litros = new TextField();

        Label labelImp = new Label("Impuestos internos");
        TextField impInt = new TextField();

        Label icl = new Label("ICL");
        TextField iclInput = new TextField();

        //combobox
        ComboBox<String> comboBox = new ComboBox<>();
        comboBox.setPrefWidth(300);
        comboBox.setVisible(false);
        comboBox.setManaged(false);

        //checkbox y su label
        Label obtIcl = new Label("ICL Auto.");
        CheckBox checkBox = new CheckBox();

        //botones
        Button submit = new Button("Obtener");
        Button clean = new Button("Limpiar");

        //label de resultado
        Label result = new Label();
        result.setStyle("-fx-font-weight: bold;");
        result.setVisible(false);

        //organiza icl y checkbox a lo ancho
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox fila = new HBox(10, icl, spacer, obtIcl, checkBox);
        fila.setAlignment(Pos.CENTER);
        fila.setPrefWidth(250);

        //organiza los botones
        Region spacer2 = new Region();
        HBox.setHgrow(spacer2, Priority.ALWAYS);

        HBox buttons = new HBox(submit,spacer2, clean);
        buttons.setAlignment(Pos.CENTER);
        buttons.setPrefWidth(250);

        //comportamiento del checkbox
        checkBox.selectedProperty().addListener((obs, wasSelected, isSelected) -> {
            if(isSelected){
                //loader.setVisible(true);
                comboBox.getItems().clear();
                comboBox.getItems().addAll(traverseTable(driver, "//table"));
            }

            comboBox.setVisible(isSelected);
            comboBox.setManaged(isSelected);

            iclInput.setVisible(!isSelected);
            iclInput.setManaged(!isSelected);
        });

        //funcionalidad del boton submit
        submit.setOnAction(e -> {
            WebElement link = driver.findElement(By.xpath("//a[text()='"+comboBox.getValue()+"']"));
            String pdfUrl = link.getAttribute("href");

            Double lts = Double.valueOf(litros.getText());
            Double impInternos = Double.valueOf(impInt.getText());

            DecimalFormat df = new DecimalFormat("#.00");

            try {
                Double iclSelected = lts * obtainNumberPDF(pdfUrl);
                Double idc = impInternos - iclSelected;
                Double noGrav = (iclSelected * 0.55) + idc;
                Double itc = iclSelected * 0.45;

                result.setVisible(true);
                result.setText("NO GRAVADO: " + df.format(noGrav) + "\nICL: " + df.format(itc));
            } catch (IOException ex) {
                throw new RuntimeException(ex);
            }

        });

        //funcionalidad limpiar
        clean.setOnAction(e -> {
            litros.clear();
            impInt.clear();
            result.setText("");
        });

        //principal
        VBox root = new VBox(10,
                labelLit, litros,
                labelImp, impInt,
                fila,
                iclInput,
                comboBox,
                buttons,
                result);
        root.setPadding(new Insets(20));

        //scene y stage
        Scene scene = new Scene(root, 250,300);
        stage.setScene(scene);
        stage.setTitle("Obtener ICL");
        stage.show();
    }

    public static Double obtainNumberPDF (String url) throws IOException {
        Double num = 0.0;

        URL urlPdf = new URL(url);
        InputStream is = urlPdf.openStream();
        BufferedInputStream fileToParse = new BufferedInputStream(is);
        PDDocument document = Loader.loadPDF(fileToParse.readAllBytes());

        PDFTextStripper stripper = new PDFTextStripper();
        String[] text = stripper.getText(document).split("\\R");

        Pattern pattern = Pattern.compile("\\b\\d{1,3}(?:,\\d{3})*\\b");
        Matcher matcher;
        for (String line: text){
            if(line.contains("GAS OIL")){
                matcher = pattern.matcher(line);
                if(matcher.find()){
                    num = Double.valueOf(matcher.group().replace(",","."));
                }
            }
        }
        return num;
    }

    public static List<String> traverseTable (WebDriver driver, String tableLocator){
        List<String> table_months = new ArrayList<>();
        WebElement table = driver.findElement(By.xpath(tableLocator));
        List<WebElement> rows = table.findElements(By.tagName("tr"));

        for (WebElement row:rows){
            List<WebElement> cells = row.findElements(By.tagName("td"));
            for (WebElement cell :cells){
                if(cell.getText().contains("2025")) {
                    table_months.add(cell.getText());
                }
            }
        }
        return table_months;
    }
}