package com.createfly.studio.model.recipe;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "type")
@JsonSubTypes({
        @JsonSubTypes.Type(value = SequencedAssemblyStep.DeployingStep.class, name = "deploying"),
        @JsonSubTypes.Type(value = SequencedAssemblyStep.PressingStep.class, name = "pressing"),
        @JsonSubTypes.Type(value = SequencedAssemblyStep.CuttingStep.class, name = "cutting"),
        @JsonSubTypes.Type(value = SequencedAssemblyStep.FillingStep.class, name = "filling")
})
public sealed interface SequencedAssemblyStep
        permits SequencedAssemblyStep.DeployingStep,
                SequencedAssemblyStep.PressingStep,
                SequencedAssemblyStep.CuttingStep,
                SequencedAssemblyStep.FillingStep {

    @JsonIgnoreProperties(ignoreUnknown = true)
    record DeployingStep(ItemIngredient ingredient) implements SequencedAssemblyStep {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record PressingStep() implements SequencedAssemblyStep {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    @JsonInclude(JsonInclude.Include.NON_NULL)
    record CuttingStep(@JsonProperty("processing_time") Integer processingTime) implements SequencedAssemblyStep {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record FillingStep(@JsonProperty("fluid_ingredient") FluidIngredientData fluidIngredient) implements SequencedAssemblyStep {}
}
