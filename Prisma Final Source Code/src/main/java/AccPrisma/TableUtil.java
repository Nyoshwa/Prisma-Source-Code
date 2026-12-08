package AccPrisma;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.scene.control.TableColumn;

import java.util.function.Function;

//small helper so every table in the app builds its text columns the same way
public class TableUtil {

    public static <S> TableColumn<S, String> column(String title, Function<S, String> getter, double width) {
        TableColumn<S, String> column = new TableColumn<>(title);
        column.setCellValueFactory(cell -> new ReadOnlyStringWrapper(getter.apply(cell.getValue())));
        column.setPrefWidth(width);
        return column;
    }
}
