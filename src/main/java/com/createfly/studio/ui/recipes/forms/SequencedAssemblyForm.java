package com.createfly.studio.ui.recipes.forms;

import com.createfly.studio.model.recipe.*;
import com.createfly.studio.ui.inputs.ResourceIdField;
import com.createfly.studio.ui.inputs.ResultListEditor;
import com.createfly.studio.util.Measurements;
import com.createfly.studio.viewmodel.CatalogViewModel;
import com.createfly.studio.viewmodel.I18n;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class SequencedAssemblyForm extends VBox {
    private final CatalogViewModel catalogVm;
    private final I18n i18n;
    private final Consumer<RecipeData> onChange;

    private SequencedAssemblyRecipeData current;
    private final VBox stepsBox = new VBox(8);

    public SequencedAssemblyForm(
            CatalogViewModel catalogVm,
            I18n i18n,
            SequencedAssemblyRecipeData initial,
            Consumer<RecipeData> onChange
    ) {
        this.catalogVm = catalogVm;
        this.i18n = i18n;
        this.current = initial;
        this.onChange = onChange;

        setSpacing(14);

        // Initial ingredient
        Label inLbl = new Label(i18n.tr("Исходный предмет (заготовка)", "Initial Input Ingredient"));
        inLbl.setStyle("-fx-font-weight: bold; -fx-font-size: 12px;");
        ResourceIdField inField = new ResourceIdField(
                catalogVm, i18n, ResourceIdField.Mode.ITEM_INGREDIENT, "#c:plates/gold"
        );
        inField.setValue(current.ingredient() != null ? current.ingredient().item() : "");
        inField.setOnValueChanged(id -> update(new SequencedAssemblyRecipeData(
                new ItemIngredient(id, 1), current.transitionalItem(), current.loops(),
                current.result(), current.junks(), current.sequence()
        )));

        // Transitional item
        Label transLbl = new Label(i18n.tr("Промежуточный предмет (Transitional Item)", "Transitional Item ID"));
        transLbl.setStyle("-fx-font-weight: bold; -fx-font-size: 12px;");
        ResourceIdField transField = new ResourceIdField(
                catalogVm, i18n, ResourceIdField.Mode.ITEM_OUTPUT, "create:incomplete_precision_mechanism"
        );
        transField.setValue(current.transitionalItem());
        transField.setOnValueChanged(id -> update(new SequencedAssemblyRecipeData(
                current.ingredient(), id, current.loops(),
                current.result(), current.junks(), current.sequence()
        )));

        // Loops
        Spinner<Integer> loopsSpinner = new Spinner<>(1, 100, Math.max(1, current.loops()));
        loopsSpinner.setEditable(true);
        loopsSpinner.setPrefWidth(90);
        loopsSpinner.valueProperty().addListener((o, a, loops) -> {
            if (loops != null) {
                update(new SequencedAssemblyRecipeData(
                        current.ingredient(), current.transitionalItem(), loops,
                        current.result(), current.junks(), current.sequence()
                ));
            }
        });
        HBox loopsRow = new HBox(10, new Label(i18n.tr("Количество циклов (Loops):", "Loops:")), loopsSpinner);
        loopsRow.setAlignment(Pos.CENTER_LEFT);

        // Sequence steps controls
        Button addDeployBtn = new Button("+ Deploying");
        addDeployBtn.setOnAction(e -> addStep(new SequencedAssemblyStep.DeployingStep(new ItemIngredient("", 1))));
        Button addPressBtn = new Button("+ Pressing");
        addPressBtn.setOnAction(e -> addStep(new SequencedAssemblyStep.PressingStep()));
        Button addCutBtn = new Button("+ Cutting");
        addCutBtn.setOnAction(e -> addStep(new SequencedAssemblyStep.CuttingStep(100)));
        Button addFillBtn = new Button("+ Filling");
        addFillBtn.setOnAction(e -> addStep(new SequencedAssemblyStep.FillingStep(new FluidIngredientData("", 20250))));

        HBox stepButtons = new HBox(8,
                new Label(i18n.tr("Этапы сборки:", "Sequence Steps:")),
                new Region(),
                addDeployBtn, addPressBtn, addCutBtn, addFillBtn
        );
        HBox.setHgrow(stepButtons.getChildren().get(1), Priority.ALWAYS);
        stepButtons.setAlignment(Pos.CENTER_LEFT);

        // Final Result + chance
        Label resLbl = new Label(i18n.tr("Итоговый предмет", "Final Output Result"));
        resLbl.setStyle("-fx-font-weight: bold; -fx-font-size: 12px;");
        ResourceIdField resField = new ResourceIdField(
                catalogVm, i18n, ResourceIdField.Mode.ITEM_OUTPUT, "create:precision_mechanism"
        );
        resField.setValue(current.result() != null ? current.result().item() : "");
        int initChance = current.result() != null && current.result().chance() != null
                ? (int) Math.round(current.result().chance() * 100.0) : 100;
        Spinner<Integer> chanceSpinner = new Spinner<>(1, 100, Math.clamp(initChance, 1, 100));
        chanceSpinner.setEditable(true);
        chanceSpinner.setPrefWidth(80);
        Runnable syncResult = () -> {
            int pct = chanceSpinner.getValue() == null ? 100 : chanceSpinner.getValue();
            Double ch = pct >= 100 ? null : pct / 100.0;
            update(new SequencedAssemblyRecipeData(
                    current.ingredient(), current.transitionalItem(), current.loops(),
                    new ItemResultData(resField.getValue(), 1, ch),
                    current.junks(), current.sequence()
            ));
        };
        resField.setOnValueChanged(id -> syncResult.run());
        chanceSpinner.valueProperty().addListener((o, a, b) -> syncResult.run());
        HBox resRow = new HBox(8, resField, chanceSpinner, new Label("%"));
        HBox.setHgrow(resField, Priority.ALWAYS);
        resRow.setAlignment(Pos.CENTER_LEFT);

        // Junk pool
        ResultListEditor junksEditor = new ResultListEditor(
                catalogVm, i18n, i18n.tr("Пул брака / случайного мусора (Junks)", "Scrap / Junk Pool"), 8, true
        );
        junksEditor.setResults(current.junks());
        junksEditor.setOnChange(newJunks -> update(new SequencedAssemblyRecipeData(
                current.ingredient(), current.transitionalItem(), current.loops(),
                current.result(), newJunks, current.sequence()
        )));

        getChildren().addAll(
                inLbl, inField,
                transLbl, transField,
                loopsRow,
                new Separator(),
                stepButtons,
                stepsBox,
                new Separator(),
                resLbl, resRow,
                junksEditor
        );

        rebuildSteps();
    }

    private void update(SequencedAssemblyRecipeData next) {
        this.current = next;
        onChange.accept(next);
    }

    private void addStep(SequencedAssemblyStep step) {
        List<SequencedAssemblyStep> seq = new ArrayList<>(current.sequence());
        seq.add(step);
        update(new SequencedAssemblyRecipeData(
                current.ingredient(), current.transitionalItem(), current.loops(),
                current.result(), current.junks(), seq
        ));
        rebuildSteps();
    }

    private void rebuildSteps() {
        stepsBox.getChildren().clear();
        List<SequencedAssemblyStep> seq = current.sequence();
        if (seq.isEmpty()) {
            Label empty = new Label(i18n.tr("Добавьте хотя бы 1 этап сборки выше.", "Add at least 1 assembly step above."));
            empty.setStyle("-fx-opacity: 0.65; -fx-font-size: 12px;");
            stepsBox.getChildren().add(empty);
            return;
        }

        for (int i = 0; i < seq.size(); i++) {
            final int idx = i;
            SequencedAssemblyStep step = seq.get(i);

            VBox card = new VBox(8);
            card.setPadding(new Insets(10));
            card.setStyle("-fx-border-color: rgba(128,128,128,0.35); -fx-border-radius: 6;");

            String stepTitle = switch (step) {
                case SequencedAssemblyStep.DeployingStep ignored -> (idx + 1) + ". Deploying";
                case SequencedAssemblyStep.PressingStep ignored -> (idx + 1) + ". Pressing";
                case SequencedAssemblyStep.CuttingStep ignored -> (idx + 1) + ". Cutting";
                case SequencedAssemblyStep.FillingStep ignored -> (idx + 1) + ". Filling";
            };

            Label title = new Label(stepTitle);
            title.setStyle("-fx-font-weight: bold;");

            Button upBtn = new Button("↑");
            upBtn.setDisable(idx == 0);
            upBtn.setOnAction(e -> moveStep(idx, -1));

            Button downBtn = new Button("↓");
            downBtn.setDisable(idx == seq.size() - 1);
            downBtn.setOnAction(e -> moveStep(idx, 1));

            Button delBtn = new Button("✕");
            delBtn.setOnAction(e -> {
                List<SequencedAssemblyStep> next = new ArrayList<>(current.sequence());
                next.remove(idx);
                update(new SequencedAssemblyRecipeData(
                        current.ingredient(), current.transitionalItem(), current.loops(),
                        current.result(), current.junks(), next
                ));
                rebuildSteps();
            });

            HBox header = new HBox(6, title, new Region(), upBtn, downBtn, delBtn);
            HBox.setHgrow(header.getChildren().get(1), Priority.ALWAYS);
            header.setAlignment(Pos.CENTER_LEFT);
            card.getChildren().add(header);

            switch (step) {
                case SequencedAssemblyStep.DeployingStep dep -> {
                    ResourceIdField f = new ResourceIdField(
                            catalogVm, i18n, ResourceIdField.Mode.ITEM_INGREDIENT, "create:cogwheel"
                    );
                    f.setValue(dep.ingredient() != null ? dep.ingredient().item() : "");
                    f.setOnValueChanged(id -> replaceStep(idx, new SequencedAssemblyStep.DeployingStep(new ItemIngredient(id, 1))));
                    card.getChildren().add(f);
                }
                case SequencedAssemblyStep.PressingStep ignored -> {
                    Label hint = new Label(i18n.tr("Прессование механическим прессом", "Mechanical Press stamp step"));
                    hint.setStyle("-fx-opacity: 0.7; -fx-font-size: 11px;");
                    card.getChildren().add(hint);
                }
                case SequencedAssemblyStep.CuttingStep cut -> {
                    int ticks = cut.processingTime() != null ? cut.processingTime() : 100;
                    Spinner<Double> sec = new Spinner<>(0.5, 300.0, Math.max(0.5, Measurements.ticksToSeconds(ticks)), 0.5);
                    sec.setEditable(true);
                    sec.setPrefWidth(100);
                    sec.valueProperty().addListener((o, a, s) -> {
                        if (s != null) {
                            replaceStep(idx, new SequencedAssemblyStep.CuttingStep(Measurements.secondsToTicks(s)));
                        }
                    });
                    HBox row = new HBox(8, new Label(i18n.tr("Время распила (сек):", "Cutting time (sec):")), sec);
                    row.setAlignment(Pos.CENTER_LEFT);
                    card.getChildren().add(row);
                }
                case SequencedAssemblyStep.FillingStep fill -> {
                    ResourceIdField flField = new ResourceIdField(
                            catalogVm, i18n, ResourceIdField.Mode.FLUID_INGREDIENT, "minecraft:lava"
                    );
                    String initFl = fill.fluidIngredient() != null ? fill.fluidIngredient().fluid() : "";
                    int initMb = fill.fluidIngredient() != null ? Math.max(1, Measurements.dropletsToMb(fill.fluidIngredient().amount())) : 250;
                    flField.setValue(initFl);

                    Spinner<Integer> mbSpinner = new Spinner<>(1, 100_000, initMb, 50);
                    mbSpinner.setEditable(true);
                    mbSpinner.setPrefWidth(100);

                    Runnable syncFill = () -> {
                        int mb = mbSpinner.getValue() == null ? 250 : mbSpinner.getValue();
                        replaceStep(idx, new SequencedAssemblyStep.FillingStep(
                                new FluidIngredientData(flField.getValue(), Measurements.mbToDroplets(mb))
                        ));
                    };
                    flField.setOnValueChanged(id -> syncFill.run());
                    mbSpinner.valueProperty().addListener((o, a, b) -> syncFill.run());

                    HBox row = new HBox(8, flField, mbSpinner, new Label("mB"));
                    HBox.setHgrow(flField, Priority.ALWAYS);
                    row.setAlignment(Pos.CENTER_LEFT);
                    card.getChildren().add(row);
                }
            }

            stepsBox.getChildren().add(card);
        }
    }

    private void moveStep(int idx, int delta) {
        int target = idx + delta;
        List<SequencedAssemblyStep> seq = new ArrayList<>(current.sequence());
        if (target < 0 || target >= seq.size()) return;
        SequencedAssemblyStep tmp = seq.get(idx);
        seq.set(idx, seq.get(target));
        seq.set(target, tmp);
        update(new SequencedAssemblyRecipeData(
                current.ingredient(), current.transitionalItem(), current.loops(),
                current.result(), current.junks(), seq
        ));
        rebuildSteps();
    }

    private void replaceStep(int idx, SequencedAssemblyStep updatedStep) {
        List<SequencedAssemblyStep> seq = new ArrayList<>(current.sequence());
        seq.set(idx, updatedStep);
        update(new SequencedAssemblyRecipeData(
                current.ingredient(), current.transitionalItem(), current.loops(),
                current.result(), current.junks(), seq
        ));
    }
}
