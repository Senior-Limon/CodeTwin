package com.ggaek.codet.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GraphDTO {
    private List<NodeDTO> nodes;
    private List<EdgeDTO> edges;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class NodeDTO {
        private Long id;
        private String label;
        private String type;
        private String category;
        private Long parent;
        private String url;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EdgeDTO {
        private Long from;
        private Long to;
        private String label;
        private String type;
    }
}