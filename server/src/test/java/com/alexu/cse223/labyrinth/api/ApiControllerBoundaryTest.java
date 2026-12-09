package com.alexu.cse223.labyrinth.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.alexu.cse223.labyrinth.facade.GameFacade;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class ApiControllerBoundaryTest {

    @Test
    void restControllersDependOnlyOnTheApplicationFacade() {
        List<Class<?>> controllers = List.of(GameController.class, LevelController.class, MazeController.class);

        for (Class<?> controller : controllers) {
            List<Class<?>> collaboratorTypes = Arrays.stream(controller.getDeclaredFields())
                    .filter(field -> !Modifier.isStatic(field.getModifiers()))
                    .map(java.lang.reflect.Field::getType)
                    .toList();
            assertEquals(List.of(GameFacade.class), collaboratorTypes,
                    controller.getSimpleName() + " must depend only on GameFacade");
        }
    }
}
