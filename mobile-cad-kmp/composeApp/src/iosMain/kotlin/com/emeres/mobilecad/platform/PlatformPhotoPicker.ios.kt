package com.emeres.mobilecad.platform

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import org.jetbrains.skia.Image
import platform.Foundation.NSData
import platform.Foundation.NSDate
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.dataWithContentsOfFile
import platform.Foundation.timeIntervalSince1970
import platform.Foundation.writeToFile
import platform.UIKit.UIApplication
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.UIKit.UIImagePickerController
import platform.UIKit.UIImagePickerControllerDelegateProtocol
import platform.UIKit.UIImagePickerControllerOriginalImage
import platform.UIKit.UIImagePickerControllerSourceType
import platform.UIKit.UINavigationControllerDelegateProtocol
import platform.UIKit.UIViewController
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import platform.posix.memcpy

@OptIn(ExperimentalForeignApi::class)
actual object PlatformPhotoPicker {
    // Keep strong reference to delegate while picker is presented
    private var activeDelegate: NSObject? = null

    private fun topViewController(): UIViewController? {
        var vc = UIApplication.sharedApplication.keyWindow?.rootViewController
        while (vc?.presentedViewController != null) {
            vc = vc.presentedViewController
        }
        return vc
    }

    actual fun pickPhoto(
        fromCamera: Boolean,
        onPhotoPicked: (filePath: String) -> Unit,
        onError: (String) -> Unit
    ) {
        dispatch_async(dispatch_get_main_queue()) {
            val presenter = topViewController()
            if (presenter == null) {
                onError("Unable to present photo picker")
                return@dispatch_async
            }

            val sourceType = if (fromCamera &&
                UIImagePickerController.isSourceTypeAvailable(
                    UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypeCamera
                )
            ) {
                UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypeCamera
            } else {
                UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypePhotoLibrary
            }

            val picker = UIImagePickerController().apply {
                this.sourceType = sourceType
                allowsEditing = false
            }

            val delegate = object : NSObject(),
                UIImagePickerControllerDelegateProtocol,
                UINavigationControllerDelegateProtocol {

                override fun imagePickerController(
                    picker: UIImagePickerController,
                    didFinishPickingMediaWithInfo: Map<Any?, *>
                ) {
                    val image = didFinishPickingMediaWithInfo[UIImagePickerControllerOriginalImage] as? UIImage
                    picker.dismissViewControllerAnimated(true) {
                        activeDelegate = null
                        if (image != null) {
                            val jpeg = UIImageJPEGRepresentation(image, 0.65)
                            if (jpeg != null) {
                                val stamp = (NSDate().timeIntervalSince1970 * 1000.0).toLong()
                                val path = "${NSTemporaryDirectory()}cad_scene_$stamp.jpg"
                                if (jpeg.writeToFile(path, atomically = true)) {
                                    onPhotoPicked(path)
                                } else {
                                    onError("Failed to save compressed photo")
                                }
                            } else {
                                onError("Failed to compress photo")
                            }
                        } else {
                            onError("No image selected")
                        }
                    }
                }

                override fun imagePickerControllerDidCancel(picker: UIImagePickerController) {
                    picker.dismissViewControllerAnimated(true) {
                        activeDelegate = null
                    }
                }
            }

            activeDelegate = delegate
            picker.delegate = delegate
            presenter.presentViewController(picker, animated = true, completion = null)
        }
    }

    actual fun loadImageBitmap(filePath: String): ImageBitmap? {
        return try {
            val data = NSData.dataWithContentsOfFile(filePath) ?: return null
            val len = data.length.toInt()
            if (len <= 0) return null
            val bytes = ByteArray(len)
            bytes.usePinned { pinned ->
                memcpy(pinned.addressOf(0), data.bytes, data.length)
            }
            Image.makeFromEncoded(bytes).toComposeImageBitmap()
        } catch (_: Throwable) {
            null
        }
    }
}
