/*
 *    Copyright 2018-2021 Prebid.org, Inc.
 *
 *    Licensed under the Apache License, Version 2.0 (the "License");
 *    you may not use this file except in compliance with the License.
 *    You may obtain a copy of the License at
 *
 *        http://www.apache.org/licenses/LICENSE-2.0
 *
 *    Unless required by applicable law or agreed to in writing, software
 *    distributed under the License is distributed on an "AS IS" BASIS,
 *    WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *    See the License for the specific language governing permissions and
 *    limitations under the License.
 */

package org.prebid.mobile.rendering.views.webview;

import android.widget.FrameLayout;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

import static org.junit.Assert.assertNotSame;

/**
 * Asserts that a pooled PrebidWebView* holds no instance field pointing at a given object
 * (MOB-90879: a retained Animation kept the old ViewRootImpl and destroyed Activity alive).
 * Only the SDK's own classes are scanned, stopping at FrameLayout.
 */
final class HeldReferenceAssertions {

    private HeldReferenceAssertions() {
    }

    static void assertNoFieldReferences(Object holder, Object target) throws IllegalAccessException {
        for (Class<?> c = holder.getClass(); c != null && c != FrameLayout.class; c = c.getSuperclass()) {
            for (Field field : c.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers()) || field.getType().isPrimitive()) {
                    continue;
                }
                field.setAccessible(true);
                assertNotSame(
                    c.getSimpleName() + "." + field.getName() + " still references " + target,
                    target,
                    field.get(holder)
                );
            }
        }
    }
}
