package me.domino.fa2.ui.pages.search.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.FontFamily
import ddd.ui.patterns.search.SearchInput
import ddd.ui.patterns.search.SyntaxExample
import ddd.ui.patterns.search.SyntaxRow
import fa2.shared.generated.resources.Res
import fa2.shared.generated.resources.fa_search_syntax_and
import fa2.shared.generated.resources.fa_search_syntax_example
import fa2.shared.generated.resources.fa_search_syntax_fields
import fa2.shared.generated.resources.fa_search_syntax_grouping
import fa2.shared.generated.resources.fa_search_syntax_not
import fa2.shared.generated.resources.fa_search_syntax_or
import fa2.shared.generated.resources.fa_search_syntax_phrase
import fa2.shared.generated.resources.fa_search_syntax_proximity
import fa2.shared.generated.resources.fa_search_syntax_quorum
import fa2.shared.generated.resources.query
import fa2.shared.generated.resources.search_query_example
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SearchQueryInput(
    value: String,
    onValueChange: (String) -> Unit,
    onSubmit: () -> Unit,
    canSubmit: Boolean,
) {
  SearchInput(
      value,
      onValueChange,
      onSubmit,
      canSubmit,
      placeholder = stringResource(Res.string.search_query_example),
      label = stringResource(Res.string.query),
  ) { onTokenSelected ->
    SyntaxRow(stringResource(Res.string.fa_search_syntax_and)) {
      SyntaxExample("", "fender & rednef", onTokenSelected, "and", "& ")
    }
    SyntaxRow(stringResource(Res.string.fa_search_syntax_or)) {
      SyntaxExample("", "fender | rednef", onTokenSelected, "or", "| ")
    }
    SyntaxRow(stringResource(Res.string.fa_search_syntax_not)) {
      SyntaxExample("", "rednef -fender", onTokenSelected, "not", "-")
      SyntaxExample("", "rednef !fender", onTokenSelected, "not-bang", "!")
    }
    SyntaxRow(stringResource(Res.string.fa_search_syntax_grouping)) {
      SyntaxExample("", "fox & (box | socks)", onTokenSelected, "grouping", "()", 1)
    }
    SyntaxRow(stringResource(Res.string.fa_search_syntax_fields)) {
      for (field in listOf("title", "message", "lower", "keywords")) {
        SyntaxExample("@", field, onTokenSelected, field, "@" + field + " ")
      }
    }
    SyntaxRow(stringResource(Res.string.fa_search_syntax_phrase)) {
      SyntaxExample("", "\"quick brown fox\"", onTokenSelected, "phrase", "\"\"", 1)
    }
    SyntaxRow(stringResource(Res.string.fa_search_syntax_proximity)) {
      SyntaxExample("", "\"quick brown fox\"~3", onTokenSelected, "proximity", "\"\"~3", 1)
    }
    SyntaxRow(stringResource(Res.string.fa_search_syntax_quorum)) {
      SyntaxExample(
          "",
          "\"red_fox gray_fox arctic_fox fennec swift_fox kit_fox\"/2",
          onTokenSelected,
          "quorum",
          "\"\"/2",
          1,
      )
    }
    SyntaxRow(stringResource(Res.string.fa_search_syntax_example)) {
      Text("(fender | rednef) -truck @keywords plushie", fontFamily = FontFamily.Monospace)
    }
  }
}
