package dev.anilbeesetti.nextplayer.core.ui.designsystem

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AppSettingsAlt
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Deselect
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.DoubleArrow
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.FilterFrames
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.FlipToBack
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Headset
import androidx.compose.material.icons.rounded.HeadsetOff
import androidx.compose.material.icons.rounded.HideSource
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.LocalMovies
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MiscellaneousServices
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PanToolAlt
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Pinch
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.ResetTv
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ScreenRotationAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SmartButton
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.SwipeVertical
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Timelapse
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.vector.group
import androidx.compose.ui.unit.dp

object NextIcons {
    val Add = Icons.Rounded.Add
    val LiveTv = Icons.Rounded.LiveTv
    val VideoLibrary = Icons.Rounded.VideoLibrary
    val Appearance = Icons.Rounded.Palette
    val ArrowBack = Icons.AutoMirrored.Rounded.ArrowBack
    val ArrowForward = Icons.AutoMirrored.Rounded.ArrowForward
    val ArrowDownward = Icons.Rounded.ArrowDownward
    val ArrowUpward = Icons.Rounded.ArrowUpward
    val Audio = Icons.Rounded.Audiotrack
    val Background = Icons.Rounded.FlipToBack
    val Bold = Icons.Rounded.FormatBold
    val Brightness = Icons.Rounded.BrightnessHigh
    val Calendar = Icons.Rounded.CalendarMonth
    val Caption = Icons.Rounded.ClosedCaption
    val Check = Icons.Rounded.Check
    val CheckBox = Icons.Rounded.CheckCircle
    val CheckBoxOutline = Icons.Rounded.RadioButtonUnchecked
    val Contrast = Icons.Rounded.Contrast
    val DarkMode = Icons.Rounded.DarkMode
    val DashBoard = Icons.Rounded.Dashboard
    val Decoder = Icons.Rounded.DeveloperBoard
    val Delete = Icons.Rounded.Delete
    val DoubleTap = Icons.Rounded.DoubleArrow
    val Edit = Icons.Rounded.Edit
    val Fast = Icons.Rounded.FastForward
    val FileOpen = Icons.Rounded.FileOpen
    val Focus = Icons.Rounded.CenterFocusStrong
    val Folder = Icons.Rounded.Folder
    val FolderOff = Icons.Rounded.FolderOff
    val Font = Icons.Rounded.FontDownload
    val FontSize = Icons.Rounded.FormatSize
    val Headset = Icons.Rounded.Headset
    val HeadsetOff = Icons.Rounded.HeadsetOff
    val Info = Icons.Rounded.Info
    val HiddenChannels = Icons.Rounded.VisibilityOff
    val Home = Icons.Rounded.Home
    val HomeOutline = Icons.Outlined.Home
    val Network = Icons.Rounded.Lan
    val Cloud = Icons.Rounded.Cloud
    val Dns = Icons.Rounded.Dns
    val Storage = Icons.Rounded.Storage
    val Language = Icons.Rounded.Translate
    val Length = Icons.Rounded.Straighten
    val Link = Icons.Rounded.Link
    val Location = Icons.Rounded.LocationOn
    val Movie = Icons.Rounded.LocalMovies
    val Pip = Icons.Rounded.PictureInPictureAlt
    val Pinch = Icons.Rounded.Pinch
    val Play = Icons.Rounded.PlayArrow
    val Player = Icons.Rounded.PlayCircle
    val Playlist = Icons.AutoMirrored.Rounded.PlaylistPlay
    val PlaylistAdd = Icons.AutoMirrored.Rounded.PlaylistAdd
    val Priority = Icons.Rounded.PriorityHigh
    val Replay = Icons.Rounded.Replay10
    val Resume = Icons.Rounded.ResetTv
    val Rotation = Icons.Rounded.ScreenRotationAlt
    val Search = Icons.Rounded.Search
    val Selection = Icons.Rounded.DoneAll
    val Settings = Icons.Rounded.Settings
    val Share = Icons.Rounded.Share
    val SmartButton = Icons.Rounded.SmartButton
    val Style = Icons.Rounded.Style
    val Subtitle = Icons.Rounded.Subtitles
    val Size = Icons.AutoMirrored.Rounded.CompareArrows
    val Sensitivity = Icons.Rounded.Tune
    val Speed = Icons.Rounded.Speed
    val SwipeHorizontal = Icons.Rounded.Swipe
    val SwipeVertical = Icons.Rounded.SwipeVertical
    val Tap = Icons.Rounded.TouchApp
    val Timer = Icons.Rounded.Timer
    val Battery = Icons.Rounded.BatteryStd
    val Clock = Icons.Rounded.Schedule
    val PlaybackTime = Icons.Rounded.Timelapse
    val Title = Icons.Rounded.Title
    val Update = Icons.Rounded.Update
    val Video = Icons.Rounded.Movie
    val VolumeUp = Icons.AutoMirrored.Rounded.VolumeUp
    val ButtonsPosition = Icons.Rounded.AppSettingsAlt
    val Close = Icons.Rounded.Close
    val History = Icons.Rounded.History
    val Trakt = Icons.Rounded.Sync
    val Pan = Icons.Rounded.PanToolAlt
    val HideSource = Icons.Rounded.HideSource
    val SelectAll = Icons.Rounded.SelectAll
    val DeselectAll = Icons.Rounded.Deselect
    val FastForward = Icons.Rounded.FastForward
    val BugReport = Icons.Rounded.BugReport
    val Copy = Icons.Rounded.ContentCopy
    val Move = Icons.AutoMirrored.Rounded.DriveFileMove
    val ExtraSettings = Icons.Rounded.MiscellaneousServices
    val MoreVert = Icons.Rounded.MoreVert
    val More = Icons.Rounded.MoreHoriz
    val DeleteSweep = Icons.Rounded.DeleteSweep
    val Image = Icons.Rounded.Image
    val Frame = Icons.Rounded.FilterFrames
    val Lock = Icons.Rounded.Lock
    val Fingerprint = Icons.Rounded.Fingerprint
    val DragHandle = Icons.Rounded.DragHandle
    val Reorder = Icons.Rounded.SwapVert

    /** Material Symbols "resume" (play with a bar), for Continue watching. */
    val ContinueWatching: ImageVector by lazy {
        ImageVector.Builder(
            name = "Resume",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 960f,
            viewportHeight = 960f,
        )
            .apply {
                group(translationY = 960f) {
                    addPath(
                        pathData = addPathNodes(
                            "M240-280v-400q0-17 11.5-28.5T280-720q17 0 28.5 11.5T320-680v400" +
                                "q0 17-11.5 28.5T280-240q-17 0-28.5-11.5T240-280Z" +
                                "m221 4q-20 12-40.5 0T400-311v-338q0-23 20.5-35t40.5 0l282 170q20 12 20 34t-20 34L461-276Z",
                        ),
                        fill = SolidColor(Color.Black),
                    )
                }
            }
            .build()
    }

    /** Material Symbols "tv_guide" (rounded), for the Live TV programme guide. */
    val TvGuide: ImageVector by lazy {
        ImageVector.Builder(
            name = "TvGuide",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 960f,
            viewportHeight = 960f,
        )
            .apply {
                addPath(
                    pathData = addPathNodes(
                        "M200,840Q167,840 143.5,816.5Q120,793 120,760L120,200" +
                            "Q120,167 143.5,143.5Q167,120 200,120L760,120Q793,120 816.5,143.5" +
                            "Q840,167 840,200L840,760Q840,793 816.5,816.5Q793,840 760,840" +
                            "L200,840ZM200,760L760,760Q760,760 760,760Q760,760 760,760L760,200" +
                            "Q760,200 760,200Q760,200 760,200L200,200Q200,200 200,200" +
                            "Q200,200 200,200L200,760Q200,760 200,760Q200,760 200,760ZM200,200" +
                            "L200,200Q200,200 200,200Q200,200 200,200L200,760Q200,760 200,760" +
                            "Q200,760 200,760L200,760Q200,760 200,760Q200,760 200,760L200,200" +
                            "Q200,200 200,200Q200,200 200,200ZM320,400L320,600" +
                            "Q320,617 331.5,628.5Q343,640 360,640Q377,640 388.5,628.5" +
                            "Q400,617 400,600L400,400L470,400L551,616Q555,627 564.5,633.5" +
                            "Q574,640 586,640L614,640Q626,640 635.5,633.5Q645,627 649,616" +
                            "L737,382Q745,359 731.5,339.5Q718,320 694,320Q679,320 666.5,329" +
                            "Q654,338 649,352L600,500L549,347Q545,335 534.5,327.5" +
                            "Q524,320 511,320L240,320Q223,320 211.5,331.5Q200,343 200,360" +
                            "Q200,377 211.5,388.5Q223,400 240,400L320,400Z",
                    ),
                    fill = SolidColor(Color.Black),
                )
            }
            .build()
    }
}
