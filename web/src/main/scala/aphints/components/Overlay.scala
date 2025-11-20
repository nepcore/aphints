package aphints.components

import com.raquo.laminar.api.L.{*, given}
import animus._

enum OverlayType:
  case full extends OverlayType
  case element extends OverlayType

def Overlay(t: OverlayType, content: Element): Element =
  val $opacity = Var[Double](0)
  $opacity.update(_ => 1)
  div(
    className := s"overlay-wrapper $t",
    opacity <-- $opacity.signal.spring,
    div(
      className := "overlay",
      content
    )
  )
