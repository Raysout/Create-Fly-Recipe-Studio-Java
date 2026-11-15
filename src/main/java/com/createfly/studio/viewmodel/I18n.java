package com.createfly.studio.viewmodel;

import com.createfly.studio.model.recipe.RecipeCategory;
import com.createfly.studio.service.SettingsService;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

public class I18n {
    private final SettingsService settings;
    private final StringProperty language = new SimpleStringProperty("ru");

    public I18n(SettingsService settings) {
        this.settings = settings;
        this.language.set(settings.getLanguage());
    }

    public StringProperty languageProperty() {
        return language;
    }

    public String getLanguage() {
        return language.get();
    }

    public boolean isRu() {
        return "ru".equals(language.get());
    }

    public void setLanguage(String lang) {
        String normalized = "en".equals(lang) ? "en" : "ru";
        language.set(normalized);
        settings.setLanguage(normalized);
    }

    public void toggleLanguage() {
        setLanguage(isRu() ? "en" : "ru");
    }

    public String tr(String ru, String en) {
        return isRu() ? ru : en;
    }

    public String categoryName(RecipeCategory category) {
        return switch (category) {
            case MIXING -> tr("Смешивание (Mixing)", "Mixing");
            case COMPACTING -> tr("Прессование в чаше (Compacting)", "Compacting");
            case CRUSHING -> tr("Дробление (Crushing)", "Crushing");
            case PRESSING -> tr("Прессование (Pressing)", "Pressing");
            case SAWING -> tr("Распил (Sawing)", "Sawing");
            case SANDPAPER_POLISHING -> tr("Полировка наждачкой", "Sandpaper Polishing");
            case MECHANICAL_CRAFTING -> tr("Механический крафт", "Mechanical Crafting");
            case SPLASHING -> tr("Промывка водой (Splashing)", "Splashing");
            case HAUNTING -> tr("Призрачное копчение (Haunting)", "Haunting");
            case BULK_PROCESSING -> tr("Массовая обработка (Bulk)", "Bulk Processing");
            case DEPLOYING -> tr("Манипуляция рукой (Deploying)", "Deploying");
            case ITEM_APPLICATION -> tr("Применение предмета", "Item Application");
            case FILLING -> tr("Наполнение жидкостью (Filling)", "Filling");
            case DRAINING -> tr("Слив жидкости (Draining)", "Draining");
            case SEQUENCED_ASSEMBLY -> tr("Последовательная сборка", "Sequenced Assembly");
        };
    }

    public String categoryDescription(RecipeCategory category) {
        return switch (category) {
            case MIXING -> tr("Смешивает до 9 предметов и 2 жидкостей в чаше", "Mixes up to 9 items and 2 fluids in a basin");
            case COMPACTING -> tr("Сжимает ингредиенты в компактные результаты", "Presses ingredients into dense compact results");
            case CRUSHING -> tr("Перемалывает блоки и руды дробящими колёсами", "Grinds blocks and items with crushing wheels");
            case PRESSING -> tr("Пресс расплющивает слитки в листы и пластины", "Flattens ingots into plates and sheets");
            case SAWING -> tr("Распиливает брёвна и предметы механической пилой", "Cuts logs and items with the mechanical saw");
            case SANDPAPER_POLISHING -> tr("Полирует самоцветы и материалы наждачной бумагой", "Polishes rough gems with sandpaper");
            case MECHANICAL_CRAFTING -> tr("Фигурный крафт на сетке механических сборщиков до 9x9", "Shaped crafting in configurable grid up to 9x9");
            case SPLASHING -> tr("Промывка веером сквозь поток воды", "Fan washing with water air stream");
            case HAUNTING -> tr("Трансмутация предметов веером сквозь огонь душ", "Fan ghostly transmutation with soul fire air stream");
            case BULK_PROCESSING -> tr("Массовая плавка, копчение или обжиг веером", "Fan blasting, smoking, or smelting of items");
            case DEPLOYING -> tr("Механическая рука применяет предмет к цели", "Mechanical hand uses or deploys items onto targets");
            case ITEM_APPLICATION -> tr("Применение инструмента/предмета к целевому блоку", "Application of items/tools onto target blocks");
            case FILLING -> tr("Дозатор (Spout) заливает жидкость в контейнер или предмет", "Spout fills liquid into container or base item");
            case DRAINING -> tr("Слив (Item Drain) извлекает жидкость из контейнера", "Item drain extracts fluid from container item");
            case SEQUENCED_ASSEMBLY -> tr("Многоэтапный конвейер сборки с промежуточным предметом", "Multi-step cyclic assembly line with transitional items");
        };
    }
}
