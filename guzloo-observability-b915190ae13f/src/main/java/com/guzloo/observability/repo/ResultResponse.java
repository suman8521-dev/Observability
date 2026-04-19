package com.guzloo.observability.repo;

import lombok.Data;
import lombok.Setter;

@Data
@Setter
public class ResultResponse {

    private MetadataResponse response;
    private Object data;

}
