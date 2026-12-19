package com.streamforge.assistant.catalog;

import com.streamforge.assistant.model.TitleDto;
import java.util.List;

public interface CatalogSource {
    List<TitleDto> listTitles();
}
