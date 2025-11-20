package aphints.components

import com.raquo.laminar.api.L.{*, given}

def Loader(size: String = "1em") =
  div(
    className := "loader-wrapper",
    fontSize := size,
    div(className := "loader")
  )
