package com.createfly.studio.ui.recipes.forms;

import com.createfly.studio.model.recipe.ItemIngredient;
import com.createfly.studio.model.recipe.ItemResultData;
import com.createfly.studio.model.recipe.MechanicalCraftingRecipeData;
import com.createfly.studio.model.recipe.RecipeData;
import com.createfly.studio.ui.inputs.ResourceIdField;
import com.createfly.studio.viewmodel.CatalogViewModel;
import com.createfly.studio.viewmodel.I18n;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.*;
import java.util.function.Consumer;

public class MechanicalCraftingForm extends VBox {
    private final CatalogViewModel catalogVm;
    private final I18n i18n;
    private final Consumer<RecipeData> onChange;

    private MechanicalCraftingRecipeData current;
    private final GridPane gridPane = new GridPane();
    private final VBox keysBox = new VBox(8);

    public MechanicalCraftingForm(
            CatalogViewModel catalogVm,
            I18n i18n,
            MechanicalCraftingRecipeData initial,
            Consumer<RecipeData> onChange
    ) {
        this.catalogVm = catalogVm;
        this.i18n = i18n;
        this.current = initial;
        this.onChange = onChange;

        setSpacing(14);

        int initRows = current.pattern().isEmpty() ? 3 : current.pattern().size();
        int initCols = current.pattern().isEmpty() || current.pattern().getFirst().isEmpty()
                ? 3 : current.pattern().getFirst().length();

        ComboBox<Integer> rowsBox = new ComboBox<>();
        rowsBox.getItems().setAll(1, 2, 3, 4, 5, 6, 7, 8, 9);
        rowsBox.setValue(Math.clamp(initRows, 1, 9));

        ComboBox<Integer> colsBox = new ComboBox<>();
        colsBox.getItems().setAll(1, 2, 3, 4, 5, 6, 7, 8, 9);
        colsBox.setValue(Math.clamp(initCols, 1, 9));

        rowsBox.valueProperty().addListener((o, a, r) -> {
            if (r != null && colsBox.getValue() != null) resizeGrid(r, colsBox.getValue());
        });
        colsBox.valueProperty().addListener((o, a, c) -> {
            if (c != null && rowsBox.getValue() != null) resizeGrid(rowsBox.getValue(), c);
        });

        HBox dimRow = new HBox(10,
                new Label(i18n.tr("Размер сетки (до 9x9):", "Grid Dimensions (up to 9x9):")),
                new Label(i18n.tr("Строки:", "Rows:")), rowsBox,
                new Label("×"),
                new Label(i18n.tr("Колонки:", "Cols:")), colsBox
        );
        dimRow.setAlignment(Pos.CENTER_LEFT);

        gridPane.setHgap(4);
        gridPane.setVgap(4);

        CheckBox mirroredCheck = new CheckBox(i18n.tr(
                "Разрешить зеркальный крафт (accept_mirrored)",
                "Accept Mirrored Pattern"
        ));
        mirroredCheck.setSelected(current.acceptMirrored());
        mirroredCheck.selectedProperty().addListener((o, a, val) -> {
            current = new MechanicalCraftingRecipeData(
                    current.pattern(), current.key(), current.result(), val
            );
            onChange.accept(current);
        });

        // Add Key control
        TextField newKeyInput = new TextField();
        newKeyInput.setPromptText("A");
        newKeyInput.setPrefWidth(48);
        Button addKeyBtn = new Button("+ " + i18n.tr("Добавить ключ", "Add Key"));
        addKeyBtn.setOnAction(e -> {
            String raw = newKeyInput.getText() == null ? "" : newKeyInput.getText().trim().toUpperCase(Locale.ROOT);
            if (raw.length() == 1 && !raw.equals(" ") && !current.key().containsKey(raw)) {
                Map<String, ItemIngredient> nextKey = new LinkedHashMap<>(current.key());
                nextKey.put(raw, new ItemIngredient("", 1));
                current = new MechanicalCraftingRecipeData(current.pattern(), nextKey, current.result(), current.acceptMirrored());
                newKeyInput.clear();
                rebuildKeys();
                onChange.accept(current);
            }
        });
        HBox keyHeader = new HBox(10,
                new Label(i18n.tr("Сопоставление символов и ингредиентов:", "Character Key Mapping:")),
                newKeyInput,
                addKeyBtn
        );
        keyHeader.setAlignment(Pos.CENTER_LEFT);

        // Result
        Label resLbl = new Label(i18n.tr("Результат крафта", "Crafting Result"));
        resLbl.setStyle("-fx-font-weight: bold; -fx-font-size: 12px;");
        ResourceIdField resField = new ResourceIdField(
                catalogVm, i18n, ResourceIdField.Mode.ITEM_OUTPUT, "create:crushing_wheel"
        );
        resField.setValue(current.result() != null ? current.result().item() : "");
        Spinner<Integer> resCount = new Spinner<>(1, 64,
                current.result() != null ? Math.max(1, current.result().count()) : 1);
        resCount.setEditable(true);
        resCount.setPrefWidth(76);

        Runnable syncResult = () -> {
            current = new MechanicalCraftingRecipeData(
                    current.pattern(),
                    current.key(),
                    new ItemResultData(resField.getValue(), resCount.getValue() == null ? 1 : resCount.getValue(), null),
                    current.acceptMirrored()
            );
            onChange.accept(current);
        };
        resField.setOnValueChanged(id -> syncResult.run());
        resCount.valueProperty().addListener((o, a, b) -> syncResult.run());

        HBox resRow = new HBox(8, resField, resCount);
        HBox.setHgrow(resField, Priority.ALWAYS);

        getChildren().addAll(dimRow, gridPane, mirroredCheck, new Separator(), keyHeader, keysBox, new Separator(), resLbl, resRow);
        rebuildGrid();
        rebuildKeys();
    }

    private void resizeGrid(int rows, int cols) {
        List<String> oldPattern = current.pattern();
        List<String> newPattern = new ArrayList<>();
        for (int r = 0; r < rows; r++) {
            StringBuilder row = new StringBuilder();
            String oldRow = r < oldPattern.size() ? oldPattern.get(r) : "";
            for (int c = 0; c < cols; c++) {
                row.append(c < oldRow.length() ? oldRow.charAt(c) : ' ');
            }
            newPattern.add(row.toString());
        }
        current = new MechanicalCraftingRecipeData(newPattern, current.key(), current.result(), current.acceptMirrored());
        rebuildGrid();
        onChange.accept(current);
    }

    private void rebuildGrid() {
        gridPane.getChildren().clear();
        List<String> pattern = current.pattern();
        for (int r = 0; r < pattern.size(); r++) {
            final int rowIdx = r;
            String rowStr = pattern.get(r);
            for (int c = 0; c < rowStr.length(); c++) {
                final int colIdx = c;
                char ch = rowStr.charAt(c);
                TextField cell = new TextField(ch == ' ' ? "" : String.valueOf(ch));
                cell.setPrefSize(36, 36);
                cell.setAlignment(Pos.CENTER);
                cell.setStyle("-fx-font-weight: bold; -fx-font-family: monospace;");
                cell.textProperty().addListener((obs, oldV, newV) -> {
                    String sanitized = (newV == null || newV.isEmpty())
                            ? " "
                            : String.valueOf(Character.toUpperCase(newV.charAt(newV.length() - 1)));
                    if (!sanitized.equals(" ") && !sanitized.equals(cell.getText())) {
                        cell.setText(sanitized);
                    }
                    updateCell(rowIdx, colIdx, sanitized.charAt(0));
                });
                gridPane.add(cell, colIdx, rowIdx);
            }
        }
    }

    private void updateCell(int r, int c, char ch) {
        List<String> updated = new ArrayList<>(current.pattern());
        StringBuilder row = new StringBuilder(updated.get(r));
        row.setCharAt(c, ch);
        updated.set(r, row.toString());

        Map<String, ItemIngredient> nextKey = new LinkedHashMap<>(current.key());
        boolean keyAdded = false;
        if (ch != ' ') {
            String k = String.valueOf(ch);
            if (!nextKey.containsKey(k)) {
                nextKey.put(k, new ItemIngredient("", 1));
                keyAdded = true;
            }
        }
        current = new MechanicalCraftingRecipeData(updated, nextKey, current.result(), current.acceptMirrored());
        if (keyAdded) rebuildKeys();
        onChange.accept(current);
    }

    private void rebuildKeys() {
        keysBox.getChildren().clear();
        for (Map.Entry<String, ItemIngredient> entry : current.key().entrySet()) {
            String keyChar = entry.getKey();
            ItemIngredient ing = entry.getValue();

            HBox row = new HBox(8);
            row.setAlignment(Pos.TOP_LEFT);

            Label keyBadge = new Label(keyChar);
            keyBadge.setPrefSize(32, 32);
            keyBadge.setAlignment(Pos.CENTER);
            keyBadge.setStyle("-fx-font-weight: bold; -fx-font-family: monospace; -fx-border-color: gray; -fx-border-radius: 4;");

            ResourceIdField field = new ResourceIdField(
                    catalogVm, i18n, ResourceIdField.Mode.ITEM_INGREDIENT, "create:andesite_alloy"
            );
            field.setValue(ing.item());
            HBox.setHgrow(field, Priority.ALWAYS);
            field.setOnValueChanged(newId -> {
                Map<String, ItemIngredient> nextKey = new LinkedHashMap<>(current.key());
                nextKey.put(keyChar, new ItemIngredient(newId, 1));
                current = new MechanicalCraftingRecipeData(current.pattern(), nextKey, current.result(), current.acceptMirrored());
                onChange.accept(current);
            });

            Button removeBtn = new Button("✕");
            removeBtn.setOnAction(e -> {
                Map<String, ItemIngredient> nextKey = new LinkedHashMap<>(current.key());
                nextKey.remove(keyChar);
                current = new MechanicalCraftingRecipeData(current.pattern(), nextKey, current.result(), current.acceptMirrored());
                rebuildKeys();
                onChange.accept(current);
            });

            row.getChildren().addAll(keyBadge, field, removeBtn);
            keysBox.getChildren().add(row);
        }
    }
}
