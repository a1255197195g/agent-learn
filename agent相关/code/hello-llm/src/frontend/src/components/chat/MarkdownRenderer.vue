<script setup lang="ts">
import { ref, computed, watch, nextTick } from 'vue'
import { marked } from 'marked'
import hljs from 'highlight.js'

const props = defineProps<{
  content: string
}>()

const renderedContent = ref('')

function renderMarkdown(content: string) {
  marked.setOptions({
    highlight: function(code, lang) {
      if (lang && hljs.getLanguage(lang)) {
        try {
          return hljs.highlight(code, { language: lang }).value
        } catch (e) {
          console.error(e)
        }
      }
      return code
    },
    breaks: true,
    gfm: true
  })

  return marked.parse(content) as string
}

watch(
  () => props.content,
  async (newContent) => {
    renderedContent.value = renderMarkdown(newContent)
  },
  { immediate: true }
)
</script>

<template>
  <div class="markdown-content" v-html="renderedContent"></div>
</template>

<style>
.markdown-content {
  font-size: var(--text-base);
  line-height: 1.7;
  color: var(--color-text);
}

.markdown-content h1,
.markdown-content h2,
.markdown-content h3,
.markdown-content h4,
.markdown-content h5,
.markdown-content h6 {
  margin-top: 1.5em;
  margin-bottom: 0.5em;
  font-weight: 600;
  line-height: 1.3;
  color: var(--color-text);
}

.markdown-content h1 { font-size: 1.75em; }
.markdown-content h2 { font-size: 1.5em; }
.markdown-content h3 { font-size: 1.25em; }
.markdown-content h4 { font-size: 1.1em; }

.markdown-content p {
  margin: 0.8em 0;
}

.markdown-content ul,
.markdown-content ol {
  margin: 0.8em 0;
  padding-left: 1.5em;
}

.markdown-content li {
  margin: 0.3em 0;
}

.markdown-content blockquote {
  margin: 1em 0;
  padding: 0.5em 1em;
  border-left: 4px solid var(--color-border);
  background: var(--color-bg-tertiary);
  color: var(--color-text-secondary);
}

.markdown-content code {
  font-family: var(--font-mono);
  font-size: 0.9em;
  padding: 0.2em 0.4em;
  background: var(--color-bg-tertiary);
  border-radius: var(--radius-sm);
}

.markdown-content pre {
  margin: 1em 0;
  padding: 1em;
  background: var(--color-bg);
  border-radius: var(--radius-md);
  overflow-x: auto;
}

.markdown-content pre code {
  padding: 0;
  background: none;
  font-size: var(--text-sm);
  line-height: 1.5;
}

.markdown-content a {
  color: var(--color-primary);
  text-decoration: none;
}

.markdown-content a:hover {
  text-decoration: underline;
}

.markdown-content img {
  max-width: 100%;
  height: auto;
  border-radius: var(--radius-md);
  margin: 1em 0;
}

.markdown-content table {
  width: 100%;
  margin: 1em 0;
  border-collapse: collapse;
}

.markdown-content th,
.markdown-content td {
  padding: 0.5em 1em;
  border: 1px solid var(--color-border);
  text-align: left;
}

.markdown-content th {
  background: var(--color-bg-tertiary);
  font-weight: 600;
}

.markdown-content hr {
  margin: 1.5em 0;
  border: none;
  border-top: 1px solid var(--color-border);
}

.markdown-content strong {
  font-weight: 600;
}

.markdown-content em {
  font-style: italic;
}

/* Syntax highlighting theme */
.hljs-keyword,
.hljs-selector-tag,
.hljs-title,
.hljs-section,
.hljs-doctag,
.hljs-name,
.hljs-strong {
  color: #c678dd;
}

.hljs-string,
.hljs-title.class_,
.hljs-title.class_.inherited__,
.hljs-title.function_ {
  color: #98c379;
}

.hljs-comment,
.hljs-quote {
  color: #5c6370;
  font-style: italic;
}

.hljs-number,
.hljs-variable,
.hljs-template-variable,
.hljs-tag .hljs-attr {
  color: #d19a66;
}

.hljs-attr {
  color: #e06c75;
}

.hljs-type,
.hljs-built_in,
.hljs-params {
  color: #e5c07b;
}

.hljs-symbol,
.hljs-bullet,
.hljs-link {
  color: #61aeee;
}

.hljs-meta {
  color: #abb2bf;
}

.hljs-selector-id,
.hljs-selector-class {
  color: #e06c75;
}

.hljs-addition {
  color: #98c379;
  background: rgba(152, 195, 121, 0.1);
}

.hljs-deletion {
  color: #e06c75;
  background: rgba(224, 108, 117, 0.1);
}
</style>
