package com.serhiizbarazkyi.mutate.ui.components

internal fun buildVisualSelectorScript(
    bridgeSessionTokenEscaped: String,
    initialBrowseFlag: String,
    initialSimilarFlag: String,
    hideQueuedFlag: String
): String = """
    (function() {
        var bridgeToken = "$bridgeSessionTokenEscaped";
        if (window.__mutateInitialized) {
            if (window.mutateSetBrowseMode) {
                window.mutateSetBrowseMode($initialBrowseFlag);
            }
            if (window.mutateSetMatchSimilar) {
                window.mutateSetMatchSimilar($initialSimilarFlag);
            }
            return;
        }
        window.__mutateInitialized = true;
        window.__mutateBrowseMode = $initialBrowseFlag;
        window.__mutateMatchSimilar = $initialSimilarFlag;

        window.__mutateHideQueued = $hideQueuedFlag;
        var dynamicClassRegex = /^(mutate-highlight|mutate-match-highlight|mutate-already-ignored|mutate-queued-hidden|mutate-already-tracked|mutate-queued-tracked|unroll|active|show|open|collapsed|in|fade|focus|hover|selected|expanded)$/i;

        function escapeCssIdent(ident) {
            if (window.CSS && typeof window.CSS.escape === 'function') {
                return window.CSS.escape(ident);
            }
            return ident.replace(/([^\w-])/g, function(ch) { return '\\' + ch; });
        }

        function getPatternCssSelector(el) {
            if (!(el instanceof Element)) return '';
            if (el.id) return '#' + escapeCssIdent(el.id);

            var tag = el.tagName.toLowerCase();
            var classes = el.className && typeof el.className === 'string' ?
                el.className.trim().split(/\s+/).filter(function(c) { return !dynamicClassRegex.test(c); }) : [];

            if (classes.length > 0) {
                var classSel = tag + '.' + classes.slice(0, 2).map(escapeCssIdent).join('.');
                try {
                    if (document.querySelectorAll(classSel).length === 1) {
                        return classSel;
                    }
                } catch(e) {}
            }

            var path = [];
            var curr = el;
            while (curr && curr.nodeType === Node.ELEMENT_NODE && curr.tagName.toLowerCase() !== 'body' && curr.tagName.toLowerCase() !== 'html') {
                if (curr.id) {
                    path.unshift('#' + escapeCssIdent(curr.id));
                    break;
                }
                var t = curr.tagName.toLowerCase();
                var cList = curr.className && typeof curr.className === 'string' ?
                    curr.className.trim().split(/\s+/).filter(function(c) { return !dynamicClassRegex.test(c); }) : [];
                var part = t + (cList.length > 0 ? '.' + escapeCssIdent(cList[0]) : '');
                path.unshift(part);
                curr = curr.parentElement;
            }
            return path.join(' ');
        }

        function getUniqueCssSelector(el) {
            if (!(el instanceof Element)) return '';
            if (el.id) return '#' + escapeCssIdent(el.id);

            var path = [];
            var curr = el;
            while (curr && curr.nodeType === Node.ELEMENT_NODE && curr.tagName.toLowerCase() !== 'body' && curr.tagName.toLowerCase() !== 'html') {
                if (curr.id) {
                    path.unshift('#' + escapeCssIdent(curr.id));
                    break;
                }
                var t = curr.tagName.toLowerCase();
                var cList = curr.className && typeof curr.className === 'string' ?
                    curr.className.trim().split(/\s+/).filter(function(c) { return !dynamicClassRegex.test(c); }) : [];
                var part = t + (cList.length > 0 ? '.' + escapeCssIdent(cList[0]) : '');

                var parent = curr.parentElement;
                if (parent) {
                    var sameTagSiblings = [];
                    for (var i = 0; i < parent.children.length; i++) {
                        if (parent.children[i].tagName === curr.tagName) {
                            sameTagSiblings.push(parent.children[i]);
                        }
                    }
                    if (sameTagSiblings.length > 1) {
                        var idx = sameTagSiblings.indexOf(curr) + 1;
                        part += ':nth-of-type(' + idx + ')';
                    }
                }
                path.unshift(part);
                var candidate = path.join(' > ');
                try {
                    if (document.querySelectorAll(candidate).length === 1) {
                        return candidate;
                    }
                } catch(e) {}
                curr = parent;
            }
            return path.join(' > ');
        }

        var style = document.createElement('style');
        style.innerHTML = '.mutate-highlight { box-shadow: inset 0 0 0 2px #0B57D0 !important; border-radius: 4px !important; -webkit-box-decoration-break: clone !important; box-decoration-break: clone !important; background-color: rgba(11, 87, 208, 0.18) !important; cursor: pointer !important; transition: all 0.15s ease !important; } .mutate-match-highlight { box-shadow: inset 0 0 0 1.5px rgba(11, 87, 208, 0.55) !important; border-radius: 4px !important; -webkit-box-decoration-break: clone !important; box-decoration-break: clone !important; background-color: rgba(11, 87, 208, 0.08) !important; } .mutate-already-ignored { box-shadow: inset 0 0 0 1.5px rgba(229, 57, 53, 0.65) !important; border-radius: 4px !important; -webkit-box-decoration-break: clone !important; box-decoration-break: clone !important; opacity: 0.48 !important; } .mutate-queued-hidden { display: none !important; } .mutate-already-tracked { box-shadow: inset 0 0 0 1.5px rgba(27, 107, 80, 0.65) !important; border-radius: 4px !important; -webkit-box-decoration-break: clone !important; box-decoration-break: clone !important; background-color: rgba(27, 107, 80, 0.09) !important; } .mutate-queued-tracked { box-shadow: inset 0 0 0 2px #1B6B50 !important; border-radius: 4px !important; -webkit-box-decoration-break: clone !important; box-decoration-break: clone !important; background-color: rgba(27, 107, 80, 0.16) !important; }';
        document.head.appendChild(style);

        var prevEl = null;
        var selectionHistory = [];

        function clearHighlights() {
            if (prevEl) prevEl.classList.remove('mutate-highlight');
            document.querySelectorAll('.mutate-match-highlight').forEach(function(el) {
                el.classList.remove('mutate-match-highlight');
            });
        }

        function emitSelection(selector, text, count, simCount) {
            if (window.mutateSelectorBridge) {
                window.mutateSelectorBridge.postMessage(JSON.stringify({
                    token: bridgeToken,
                    selector: selector,
                    text: text,
                    matchCount: count,
                    similarCount: simCount
                }));
            } else if (window.AndroidInterface) {
                window.AndroidInterface.onElementSelected(selector, text, count, simCount);
            }
        }

        function selectTarget(target, pushHistory) {
            if (!target || !(target instanceof Element) || target.tagName.toLowerCase() === 'body' || target.tagName.toLowerCase() === 'html') {
                return;
            }
            clearHighlights();
            target.classList.add('mutate-highlight');
            if (pushHistory) {
                selectionHistory.push(target);
            }
            prevEl = target;
            var uniqueSel = getUniqueCssSelector(target);
            var patternSel = getPatternCssSelector(target);
            var simCount = 1;
            try {
                simCount = document.querySelectorAll(patternSel).length || 1;
            } catch(e) {}
            var selector = window.__mutateMatchSimilar ? patternSel : uniqueSel;
            var count = 1;
            try {
                var matches = document.querySelectorAll(selector);
                count = matches.length;
                if (count > 1) {
                    matches.forEach(function(el) {
                        if (el !== target) el.classList.add('mutate-match-highlight');
                    });
                }
            } catch(e) {}
            var text = target.innerText ? target.innerText.trim().substring(0, 80) : '';
            emitSelection(selector, text, count, simCount);
        }

        window.mutateExpand = function() {
            if (prevEl && prevEl.parentElement && prevEl.parentElement.tagName.toLowerCase() !== 'body' && prevEl.parentElement.tagName.toLowerCase() !== 'html') {
                selectTarget(prevEl.parentElement, true);
            }
        };

        window.mutateNarrow = function() {
            if (selectionHistory.length > 1) {
                selectionHistory.pop();
                var previous = selectionHistory[selectionHistory.length - 1];
                selectTarget(previous, false);
            } else if (prevEl && prevEl.firstElementChild) {
                selectTarget(prevEl.firstElementChild, true);
            }
        };

        window.mutateReset = function() {
            clearHighlights();
            prevEl = null;
            selectionHistory = [];
        };

        window.mutateHideSelected = function() {
            if (prevEl && prevEl.tagName.toLowerCase() !== 'body' && prevEl.tagName.toLowerCase() !== 'html') {
                var toHide = prevEl;
                clearHighlights();
                prevEl = null;
                selectionHistory = [];
                toHide.style.setProperty('display', 'none', 'important');
                ensureBodyScrollable();
            }
        };

        function queryWithFallback(sel) {
            if (!sel) return [];
            try {
                var matches = document.querySelectorAll(sel);
                if (!matches || matches.length === 0) {
                    matches = document.querySelectorAll(sel.replace(/ > /g, ' '));
                }
                return matches || [];
            } catch(e) {
                return [];
            }
        }

        function ensureBodyScrollable() {
            try {
                if (getComputedStyle(document.body).overflow === 'hidden') {
                    document.body.style.overflow = 'auto';
                }
                if (getComputedStyle(document.documentElement).overflow === 'hidden') {
                    document.documentElement.style.overflow = 'auto';
                }
            } catch(e) {}
        }

        window.mutateMarkAlreadyIgnored = function(selectorsArr) {
            if (!Array.isArray(selectorsArr)) return;
            var cls = window.__mutateHideQueued ? 'mutate-already-ignored' : 'mutate-already-tracked';
            selectorsArr.forEach(function(sel) {
                queryWithFallback(sel).forEach(function(el) {
                    if (el.tagName.toLowerCase() !== 'body' && el.tagName.toLowerCase() !== 'html') {
                        el.classList.add(cls);
                    }
                });
            });
        };

        window.mutateMarkQueuedIgnored = function(sel) {
            clearHighlights();
            prevEl = null;
            selectionHistory = [];
            var cls = window.__mutateHideQueued ? 'mutate-queued-hidden' : 'mutate-queued-tracked';
            queryWithFallback(sel).forEach(function(el) {
                if (el.tagName.toLowerCase() !== 'body' && el.tagName.toLowerCase() !== 'html') {
                    el.classList.add(cls);
                }
            });
            if (window.__mutateHideQueued) {
                ensureBodyScrollable();
            }
        };

        window.mutateUnignoreSelector = function(sel) {
            queryWithFallback(sel).forEach(function(el) {
                el.classList.remove('mutate-queued-hidden');
                el.classList.remove('mutate-queued-tracked');
            });
        };

        window.mutateSetBrowseMode = function(enabled) {
            window.__mutateBrowseMode = !!enabled;
            if (enabled) {
                window.mutateReset();
            }
        };

        window.mutateSetMatchSimilar = function(enabled) {
            window.__mutateMatchSimilar = !!enabled;
            if (prevEl) {
                selectTarget(prevEl, false);
            }
        };

        window.mutateHighlightSelector = function(sel) {
            if (!sel || window.__mutateBrowseMode) return;
            try {
                var matches = document.querySelectorAll(sel);
                if (matches && matches.length > 0) {
                    clearHighlights();
                    prevEl = matches[0];
                    selectionHistory = [prevEl];
                    prevEl.classList.add('mutate-highlight');
                    if (matches.length > 1) {
                        matches.forEach(function(el, idx) {
                            if (idx > 0) el.classList.add('mutate-match-highlight');
                        });
                    }
                    var hText = prevEl.innerText ? prevEl.innerText.trim().substring(0, 80) : '';
                    emitSelection(sel, hText, matches.length, matches.length);
                    prevEl.scrollIntoView({ behavior: 'auto', block: 'center' });
                }
            } catch(e) {}
        };

        var touchStartX = 0;
        var touchStartY = 0;
        var touchMoved = false;
        var lastTouchSelectTime = 0;

        document.addEventListener('touchstart', function(e) {
            if (window.__mutateBrowseMode) return;
            if (e.touches && e.touches.length > 0) {
                touchStartX = e.touches[0].clientX;
                touchStartY = e.touches[0].clientY;
                touchMoved = false;
            }
        }, true);

        document.addEventListener('touchmove', function(e) {
            if (window.__mutateBrowseMode || touchMoved) return;
            if (e.touches && e.touches.length > 0) {
                var dx = Math.abs(e.touches[0].clientX - touchStartX);
                var dy = Math.abs(e.touches[0].clientY - touchStartY);
                if (dx > 10 || dy > 10) {
                    touchMoved = true;
                }
            }
        }, true);

        ['pointerdown', 'pointerup', 'mousedown', 'mouseup'].forEach(function(evtName) {
            document.addEventListener(evtName, function(e) {
                if (window.__mutateBrowseMode) return;
                e.stopImmediatePropagation();
            }, true);
        });

        document.addEventListener('touchend', function(e) {
            if (window.__mutateBrowseMode) return;
            if (!touchMoved) {
                e.preventDefault();
                e.stopImmediatePropagation();
                lastTouchSelectTime = Date.now();
                selectionHistory = [];
                selectTarget(e.target, true);
            }
        }, true);

        document.addEventListener('click', function(e) {
            if (window.__mutateBrowseMode) return;
            e.preventDefault();
            e.stopImmediatePropagation();
            if (Date.now() - lastTouchSelectTime < 400) return;
            selectionHistory = [];
            selectTarget(e.target, true);
        }, true);
    })();
""".trimIndent()