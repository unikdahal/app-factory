"""Opens Blender as a library with the human tool switched on, in a new empty scene."""
import bpy, math, mathutils

MH = __import__('os').environ.get('PEOPLE_SRC', '/home/claude/engine') + '/makehuman/makehuman/data'

scene = bpy.data.scenes.new('work')
bpy.context.window.scene = scene if bpy.context.window else None
bpy.ops.preferences.addon_enable(module='bl_ext.user_default.mpfb')

from bl_ext.user_default.mpfb.services.humanservice import HumanService
from bl_ext.user_default.mpfb.services.targetservice import TargetService


def human(macro, details):
    """A body from the big sliders (age, muscle...) and the small ones (nose, jaw...)."""
    m = TargetService.get_default_macro_info_dict()
    for k, v in macro.items():
        if k == 'race':
            m['race'].update(v)
        else:
            m[k] = v
    h = HumanService.create_human(macro_detail_dict=m)
    for name, w in details.items():
        names = [name.replace('*', 'l-', 1), name.replace('*', 'r-', 1)] if name.startswith('*') else [name]
        for n in names:
            p = TargetService.target_full_path(n)
            if not p:
                print('!! no target', n)
                continue
            TargetService.load_target(h, p, weight=w)
    return h


def camera(loc, at, lens=85):
    c = bpy.data.objects.new('cam', bpy.data.cameras.new('cam'))
    bpy.context.collection.objects.link(c)
    c.location = loc
    c.data.lens = lens
    c.rotation_euler = (mathutils.Vector(at) - mathutils.Vector(loc)).to_track_quat('-Z', 'Y').to_euler()
    return c


def daylight():
    w = bpy.data.worlds.new('sky')
    bpy.context.scene.world = w
    w.use_nodes = True
    bg = w.node_tree.nodes['Background']
    bg.inputs[0].default_value = (.55, .65, .8, 1)
    bg.inputs[1].default_value = .6
    s = bpy.data.objects.new('sun', bpy.data.lights.new('sun', 'SUN'))
    s.data.energy = 3.2
    s.data.angle = .05
    s.data.color = (1, .93, .82)
    s.rotation_euler = (math.radians(50), 0, math.radians(-35))
    bpy.context.collection.objects.link(s)


def shoot(cam, path, size, samples=48):
    sc = bpy.context.scene
    sc.render.engine = 'CYCLES'
    sc.cycles.samples = samples
    sc.cycles.use_denoising = True
    sc.render.resolution_x, sc.render.resolution_y = size
    sc.camera = cam
    sc.render.filepath = path
    bpy.ops.render.render(write_still=True)
