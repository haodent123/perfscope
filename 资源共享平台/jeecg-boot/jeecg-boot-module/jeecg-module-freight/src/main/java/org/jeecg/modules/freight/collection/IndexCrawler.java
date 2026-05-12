package org.jeecg.modules.freight.collection;

import org.jeecg.modules.freight.entity.FreightIndex;
import org.jeecg.modules.freight.entity.FreightIndexRouteMapping;

import java.time.LocalDate;
import java.util.List;

public interface IndexCrawler {

    String getIndexName();

    List<FreightIndex> fetchLatest();

    List<FreightIndex> fetchHistory(LocalDate fromDate, LocalDate toDate);

    List<FreightIndexRouteMapping> getRoutes();

    boolean isUpdated();
}
