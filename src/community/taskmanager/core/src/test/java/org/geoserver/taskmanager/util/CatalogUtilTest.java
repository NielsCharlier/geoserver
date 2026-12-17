/* (c) 2026 Open Source Geospatial Foundation - all rights reserved
 * This code is licensed under the GPL 2.0 license, available at the root
 * application directory.
 */
package org.geoserver.taskmanager.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import it.geosolutions.geoserver.rest.decoder.RESTDimensionInfo;
import it.geosolutions.geoserver.rest.encoder.GSResourceEncoder;
import java.util.List;
import org.geoserver.catalog.DimensionDefaultValueSetting;
import org.geoserver.catalog.DimensionDefaultValueSetting.Strategy;
import org.geoserver.catalog.DimensionPresentation;
import org.geoserver.catalog.FeatureTypeInfo;
import org.geoserver.catalog.ResourceInfo;
import org.geoserver.catalog.impl.DimensionInfoImpl;
import org.geoserver.data.test.MockData;
import org.geoserver.taskmanager.AbstractTaskManagerTest;
import org.jdom.Element;
import org.junit.Test;
import org.springframework.beans.factory.annotation.Autowired;

public class CatalogUtilTest extends AbstractTaskManagerTest {

    @Autowired
    private CatalogUtil catalogUtil;

    @Override
    protected boolean setupDataDirectory() throws Exception {
        DATA_DIRECTORY.addWellKnownType(MockData.BUILDINGS, null);
        return true;
    }

    @Test
    public void testSyncMetadataDimensionInfo() {
        FeatureTypeInfo ft = geoServer.getCatalog().getFeatureTypeByName(MockData.BUILDINGS.getLocalPart());
        assertNotNull(ft);

        DimensionInfoImpl timeDimension = new DimensionInfoImpl();
        timeDimension.setEnabled(true);
        timeDimension.setAttribute("datum");
        timeDimension.setPresentation(DimensionPresentation.LIST);
        timeDimension.setUnits("ISO8601");
        DimensionDefaultValueSetting defaultValue = new DimensionDefaultValueSetting();
        defaultValue.setStrategyType(Strategy.MINIMUM);
        timeDimension.setDefaultValue(defaultValue);
        ft.getMetadata().put(ResourceInfo.TIME, timeDimension);

        DimensionInfoImpl elevationDimension = new DimensionInfoImpl();
        elevationDimension.setEnabled(false);
        ft.getMetadata().put(ResourceInfo.ELEVATION, elevationDimension);

        GSResourceEncoder re = catalogUtil.syncMetadata(ft);

        Element metadataElem = re.getRoot().getChild("metadata");
        assertNotNull(metadataElem);

        Element timeEntry = findMetadataEntry(metadataElem, ResourceInfo.TIME);
        assertNotNull(timeEntry);
        assertNull(timeEntry.getChild(DimensionInfoImpl.class.getName()));
        Element timeDimElem = timeEntry.getChild("dimensionInfo");
        assertNotNull("Expected <dimensionInfo> child element in time metadata entry", timeDimElem);
        assertEquals("true", timeDimElem.getChildText("enabled"));
        assertEquals("datum", timeDimElem.getChildText("attribute"));
        assertEquals("LIST", timeDimElem.getChildText("presentation"));
        assertEquals("ISO8601", timeDimElem.getChildText("units"));
        assertNotNull(timeDimElem.getChild("defaultValue"));
        assertEquals("MINIMUM", timeDimElem.getChild("defaultValue").getChildText("strategy"));

        RESTDimensionInfo restTimeDim = new RESTDimensionInfo(timeEntry);
        assertTrue(restTimeDim.isEnabled());
        assertEquals("LIST", restTimeDim.getPresentation());

        Element elevationEntry = findMetadataEntry(metadataElem, ResourceInfo.ELEVATION);
        assertNotNull(elevationEntry);
        assertNull(elevationEntry.getChild(DimensionInfoImpl.class.getName()));
        Element elevationDimElem = elevationEntry.getChild("dimensionInfo");
        assertNotNull("Expected <dimensionInfo> child element in elevation metadata entry", elevationDimElem);
        assertEquals("false", elevationDimElem.getChildText("enabled"));
    }

    private Element findMetadataEntry(Element metadataElem, String key) {
        @SuppressWarnings("unchecked")
        List<Element> entries = metadataElem.getChildren("entry");
        for (Element entry : entries) {
            if (key.equals(entry.getAttributeValue("key"))) {
                return entry;
            }
        }
        return null;
    }
}
