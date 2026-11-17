package com.createfly.studio.ui.inputs;

import com.createfly.studio.model.recipe.ItemResultData;
import com.createfly.studio.viewmodel.CatalogViewModel;
import com.createfly.studio.viewmodel.I18n;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class ResultListEditor extends VBox {
    private final CatalogViewModel catalogVm;
    private final I18n i18n;
    private final int maxResults;
    private final boolean allowChance;
    private final VBox rowsBox = new VBox(8);
    private final Label emptyLabel = new Label();
    private final Button addBtn = new Button();

    private List<ItemResultData> results = new ArrayList<>();
    private Consumer<List<ItemResultData>> onChange;

    public ResultListEditor(CatalogViewModel catalogVm, I18n i18n, String titleText, int maxResults, boolean allowChance) {
        this.catalogVm = catalogVm;
        this.i18n = i18n;
        this.maxResults = maxResults;
        this.allowChance = allowChance;

        setSpacing(8);

        HBox header = new HBox(8);
        header.setAlignment(Pos.CENTER_LEFT);
        Label title = new Label(titleText);
        title.setStyle("-fx-font-weight: bold; -fx-font-size: 12px;");
        HBox spacer = new HBox();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        addBtn.setText("+ " + i18n.tr("Добавить результат", "Add Result"));
        addBtn.setOnAction(e -> {
            if (results.size() >= maxResults) return;
            results.add(new ItemResultData("", 1, null));
            rebuildRows();
            fireChange();
        });

        header.getChildren().addAll(title, spacer, addBtn);

        emptyLabel.setText(i18n.tr("Результаты не добавлены.", "No results added."));
        emptyLabel.setStyle("-fx-font-size: 12px; -fx-opacity: 0.65;");

        getChildren().addAll(header, rowsBox, emptyLabel);
        rebuildRows();
    }

    public void setResults(List<ItemResultData> list) {
        this.results = list == null ? new ArrayList<>() : new ArrayList<>(list);
        rebuildRows();
    }

    public void setOnChange(Consumer<List<ItemResultData>> onChange) {
        this.onChange = onChange;
    }

    private void rebuildRows() {
        rowsBox.getChildren().clear();
        boolean isEmpty = results.isEmpty();
        emptyLabel.setVisible(isEmpty);
        emptyLabel.setManaged(isEmpty);
        addBtn.setDisable(results.size() >= maxResults);

        for (int i = 0; i < results.size(); i++) {
            final int idx = i;
            ItemResultData res = results.get(i);

            HBox row = new HBox(8);
            row.setAlignment(Pos.TOP_LEFT);

            ResourceIdField idField = new ResourceIdField(
                    catalogVm, i18n, ResourceIdField.Mode.ITEM_OUTPUT, "create:brass_sheet"
            );
            idField.setValue(res.item());
            HBox.setHgrow(idField, Priority.ALWAYS);
            idField.setOnValueChanged(newId -> {
                ItemResultData cur = results.get(idx);
                results.set(idx, new ItemResultData(newId, cur.count(), cur.chance()));
                fireChange();
            });

            Spinner<Integer> countSpinner = new Spinner<>(1, 64, Math.max(1, res.count()));
            countSpinner.setEditable(true);
            countSpinner.setPrefWidth(74);
            countSpinner.setTooltip(new Tooltip(i18n.tr("Количество", "Count")));
            countSpinner.valueProperty().addListener((obs, oldV, newV) -> {
                if (newV != null) {
                    ItemResultData cur = results.get(idx);
                    results.set(idx, new ItemResultData(cur.item(), newV, cur.chance()));
                    fireChange();
                }
            });

            row.getChildren().addAll(idField, countSpinner);

            if (allowChance) {
                int chancePct = res.chance() == null ? 100 : (int) Math.round(res.chance() * 100.0);
                Spinner<Integer> chanceSpinner = new Spinner<>(1, 100, Math.clamp(chancePct, 1, 100));
                chanceSpinner.setEditable(true);
                chanceSpinner.setPrefWidth(78);
                chanceSpinner.setTooltip(new Tooltip(i18n.tr("Шанс (%)", "Chance (%)")));
                chanceSpinner.valueProperty().addListener((obs, oldV, newV) -> {
                    if (newV != null) {
                        ItemResultData cur = results.get(idx);
                        Double ch = newV >= 100 ? null : newV / 100.0;
                        results.set(idx, new ItemResultData(cur.item(), cur.count(), ch));
                        fireChange();
                    }
                });
                Label pctLabel = new Label("%");
                pctLabel.setStyle("-fx-padding: 6 0 0 0;");
                row.getChildren().addAll(chanceSpinner, pctLabel);
            }

            Button removeBtn = new Button("✕");
            removeBtn.setOnAction(e -> {
                results.remove(idx);
                rebuildRows();
                fireChange();
            });
            row.getChildren().add(removeBtn);

            rowsBox.getChildren().add(row);
        }
    }

    private void fireChange() {
        if (onChange != null) {
            onChange.accept(List.copyOf(results));
        }
    }
}
