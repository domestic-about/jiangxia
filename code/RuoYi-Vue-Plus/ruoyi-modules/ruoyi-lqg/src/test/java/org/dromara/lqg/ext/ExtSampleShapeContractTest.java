package org.dromara.lqg.ext;

import com.fasterxml.jackson.databind.BeanDescription;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.introspect.BeanPropertyDefinition;
import org.dromara.lqg.ext.domain.bo.ExtOrganoidSubmitBo;
import org.dromara.lqg.ext.domain.bo.ExtSampleSubmitBo;
import org.dromara.lqg.ext.domain.vo.ExtSampleDetailVo;
import org.dromara.lqg.ext.domain.vo.ExtSampleVo;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ExtSampleShapeContractTest {

    @Test
    void externalSubmitJsonAcceptsOnlySubmitFields() {
        assertEquals(Set.of("sourceUnitId", "sourceUnitName", "species", "donorName", "gender", "age",
            "hospitalNo", "tissueType", "remark"), propertiesFor(ExtSampleSubmitBo.class, false));
        assertEquals(Set.of("sourceUnitId", "sourceUnitName", "species", "organoidType", "passage", "remark"),
            propertiesFor(ExtOrganoidSubmitBo.class, false));
    }

    @Test
    void externalSampleJsonExposesOnlyWhitelistedFields() {
        assertEquals(Set.of("id", "submitNo", "sampleKind", "sourceUnitName", "species", "donorName", "gender",
            "age", "hospitalNo", "tissueType", "organoidType", "passage", "remark", "verifyStatus",
            "invalidReason", "internalNo", "submitterName", "mine", "editable", "createTime", "embeds", "docs"),
            propertiesFor(ExtSampleDetailVo.class, true));
        assertEquals(Set.of("id", "submitNo", "sampleKind", "donorNameMasked", "species", "tissueType",
            "organoidType", "verifyStatus", "invalidReason", "submitterName", "mine", "editable",
            "createTime", "updateTime"), propertiesFor(ExtSampleVo.class, true));
    }

    private Set<String> propertiesFor(Class<?> type, boolean serialization) {
        var mapper = new ObjectMapper();
        var javaType = mapper.constructType(type);
        BeanDescription bean = serialization ? mapper.getSerializationConfig().introspect(javaType)
            : mapper.getDeserializationConfig().introspect(javaType);
        return bean.findProperties().stream().map(BeanPropertyDefinition::getName).collect(Collectors.toSet());
    }
}
